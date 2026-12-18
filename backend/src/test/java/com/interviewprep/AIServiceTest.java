package com.interviewprep;

import com.fasterxml.jackson.databind.*;
import com.interviewprep.service.AIService;
import com.interviewprep.model.*;
import com.interviewprep.exception.ApiException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

/** Local mock HTTP server: validates the provider contract without spending API credits. */
class AIServiceTest {
    HttpServer server;ObjectMapper json=new ObjectMapper();AIService ai;JsonNode request;
    int status=200,delay=0;String response;String authorization;
    @BeforeEach void setup() throws Exception {
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/responses",exchange->{
            request=json.readTree(exchange.getRequestBody());authorization=exchange.getRequestHeaders().getFirst("Authorization");
            try { if(delay>0)Thread.sleep(delay);byte[] data=response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type","application/json");exchange.sendResponseHeaders(status,data.length);exchange.getResponseBody().write(data);
            }catch(InterruptedException e){Thread.currentThread().interrupt();}finally{exchange.close();}
        });server.start();
        ai=new AIService(json,"test-key","test-model",true,"http://127.0.0.1:"+server.getAddress().getPort()+"/responses",1);
    }
    @AfterEach void stop(){server.stop(0);}
    void output(Object data) throws Exception {
        response=json.writeValueAsString(Map.of("status","completed","output",List.of(Map.of("type","message","content",List.of(Map.of("type","output_text","text",json.writeValueAsString(data)))))));
    }
    Interview interview(){Interview i=new Interview();i.setJobRole("Java Developer");i.setInterviewType("Technical Interview");i.setDifficulty("Medium");return i;}
    InterviewAnswer question(){InterviewAnswer q=new InterviewAnswer();q.setQuestionText("Explain encapsulation.");q.setExpectedAnswer("Hide state and expose controlled behavior.");return q;}
    Map<String,Object> evaluation(){return Map.of("score",8,"correctPoints",List.of("State is hidden"),"missingPoints",List.of("Validation example"),"feedback","Good explanation.","improvedAnswer","Encapsulation hides state behind controlled methods.","technicalKnowledge",8,"communication",7,"accuracy",8);}
    @Test void questionGenerationUsesStructuredOutputsAndServerSideAuthentication() throws Exception {
        output(Map.of("question","Explain encapsulation.","topic","OOP","expectedAnswer","Hide state behind methods.","keyPoints",List.of("state","methods")));
        var q=ai.generate(interview(),List.of());assertThat(q.getQuestionText()).contains("encapsulation");assertThat(q.getAiGenerated()).isTrue();
        assertThat(authorization).isEqualTo("Bearer test-key");assertThat(request.path("store").asBoolean()).isFalse();
        assertThat(request.at("/text/format/type").asText()).isEqualTo("json_schema");assertThat(request.at("/text/format/strict").asBoolean()).isTrue();
        assertThat(request.path("instructions").asText()).contains("untrusted");
    }
    @Test void validEvaluationIsParsedAndScoresPreserved() throws Exception {
        output(evaluation());var result=ai.evaluate(interview(),question(),"Private fields protect state.");
        assertThat(result.score()).isEqualTo(8);assertThat(result.communication()).isEqualTo(7);assertThat(result.evaluator()).isEqualTo("AI");
    }
    @Test void malformedAndOutOfRangeResponsesAreRejected() throws Exception {
        var data=new HashMap<>(evaluation());data.put("score",100);output(data);
        assertThatThrownBy(()->ai.evaluate(interview(),question(),"answer")).isInstanceOf(ApiException.class);
        response="{broken json";
        assertThatThrownBy(()->ai.evaluate(interview(),question(),"answer")).isInstanceOf(ApiException.class);
    }
    @Test void providerErrorsAndTimeoutsGiveRecoverableErrors() throws Exception {
        status=429;response="{}";
        assertThatThrownBy(()->ai.evaluate(interview(),question(),"answer")).hasMessageContaining("quota");
        status=200;delay=1500;output(evaluation());
        assertThatThrownBy(()->ai.evaluate(interview(),question(),"answer")).hasMessageContaining("too long");
    }
    @Test void studyPlanAndDuplicateQuestionDetectionWork() throws Exception {
        output(Map.of("recommendation","Day 1: OOP. Day 2: Collections. Day 3: SQL. Day 4: Mock interview."));
        assertThat(ai.recommend(Map.of("score",60))).contains("Day 4");
        output(Map.of("question","Explain encapsulation.","topic","OOP","expectedAnswer","Hide state.","keyPoints",List.of("state")));
        assertThatThrownBy(()->ai.generate(interview(),List.of(question()))).hasMessageContaining("repeated");
    }
}
