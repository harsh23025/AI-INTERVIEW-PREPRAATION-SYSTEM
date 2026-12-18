package com.interviewprep.repository;
import com.interviewprep.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface QuestionRepository extends JpaRepository<Question,Long> { List<Question> findByDifficultyOrderById(String difficulty); }
