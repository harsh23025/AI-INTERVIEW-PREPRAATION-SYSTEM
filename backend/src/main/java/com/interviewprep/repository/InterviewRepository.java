package com.interviewprep.repository;
import com.interviewprep.model.Interview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface InterviewRepository extends JpaRepository<Interview,Long> { List<Interview> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Interview> findAllByOrderByCreatedAtDesc();
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select i from Interview i where i.id=:id")
    Optional<Interview> lockById(@org.springframework.data.repository.query.Param("id") Long id); }
