package com.interviewprep.repository;
import com.interviewprep.model.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ResumeRepository extends JpaRepository<Resume,Long> { Optional<Resume> findByUserId(Long userId); void deleteByUserId(Long userId); }
