package com.interviewprep.repository;
import com.interviewprep.model.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RecommendationRepository extends JpaRepository<Recommendation,Long> { Optional<Recommendation> findByInterviewId(Long interviewId); void deleteByInterviewId(Long interviewId); }
