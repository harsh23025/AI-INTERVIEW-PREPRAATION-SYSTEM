package com.interviewprep.repository;
import com.interviewprep.model.InterviewAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface InterviewAnswerRepository extends JpaRepository<InterviewAnswer,Long> { List<InterviewAnswer> findByInterviewIdOrderByPosition(Long interviewId);
    void deleteByInterviewId(Long interviewId); }
