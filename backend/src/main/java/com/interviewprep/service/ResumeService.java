package com.interviewprep.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewprep.exception.ApiException;
import com.interviewprep.model.Resume;
import com.interviewprep.repository.ResumeRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.*;
import static com.interviewprep.service.Views.map;
@Service
public class ResumeService {
    private final ResumeRepository resumes;private final UserService users;private final ObjectMapper json;
    public ResumeService(ResumeRepository resumes,UserService users,ObjectMapper json) { this.resumes=resumes;this.users=users;this.json=json; }
    @Transactional
    public Map<String,Object> upload(String email,MultipartFile file) {
        if(file.isEmpty() || file.getSize()>5*1024*1024) throw bad("Upload a PDF smaller than 5 MB.");
        String name=Optional.ofNullable(file.getOriginalFilename()).orElse("resume.pdf").replace('\\','/');
        name=name.substring(name.lastIndexOf('/')+1);
        if(!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) throw bad("Only PDF resumes are supported.");
        try {
            byte[] bytes=file.getBytes();
            if(bytes.length<5 || !new String(bytes,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) throw bad("This file is not a valid PDF.");
            try(var document=Loader.loadPDF(bytes)) {
                if(document.isEncrypted() || document.getNumberOfPages()>20) throw bad("Use an unencrypted resume with at most 20 pages.");
                String text=new PDFTextStripper().getText(document).trim();
                if(text.length()<30) throw bad("No readable resume text found. Upload a text-based PDF; scanned images need OCR first.");
                if(text.length()>20000) throw bad("Resume text is too long. Use a concise resume under 20,000 characters.");
                var user=users.require(email);var r=resumes.findByUserId(user.getId()).orElseGet(Resume::new);
                r.setUser(user);r.setFileName(name.substring(0,Math.min(name.length(),200)));r.setExtractedText(text);r.setUploadedAt(Instant.now());
                r.setSectionsJson(json.writeValueAsString(sections(text)));resumes.save(r);return view(r);
            }
        } catch(ApiException e) { throw e; } catch(Exception e) { throw bad("Could not read this PDF. Use an unencrypted, text-based resume."); }
    }
    private Map<String,List<String>> sections(String text) {
        Map<String,List<String>> out=new LinkedHashMap<>();
        for(String key:List.of("Summary","Skills","Education","Projects","Experience")) out.put(key,new ArrayList<>());
        String current="Summary";
        for(String line:text.split("\\R")) {
            String clean=line.trim();if(clean.isBlank()) continue;
            String lower=clean.toLowerCase(Locale.ROOT);
            if(lower.matches(".*(technical skills|skills|technologies)[: ]*")) current="Skills";
            else if(lower.matches(".*(education|qualifications|academic background)[: ]*")) current="Education";
            else if(lower.matches(".*(projects|personal projects|academic projects)[: ]*")) current="Projects";
            else if(lower.matches(".*(experience|internships|work experience)[: ]*")) current="Experience";
            else out.get(current).add(clean);
        }return out;
    }
    @Transactional(readOnly=true) public Map<String,Object> current(String email) {
        return resumes.findByUserId(users.require(email).getId()).map(this::view).orElse(map("uploaded",false));
    }
    private Map<String,Object> view(Resume r) {
        try { return map("uploaded",true,"fileName",r.getFileName(),"uploadedAt",r.getUploadedAt(),"text",r.getExtractedText(),"sections",json.readTree(r.getSectionsJson())); }
        catch(Exception e) { throw new IllegalStateException(e); }
    }
    private ApiException bad(String message) { return new ApiException(HttpStatus.BAD_REQUEST,message); }
}
