package com.interviewprep.repository;
import com.interviewprep.model.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface SkillRepository extends JpaRepository<Skill,Long> { Optional<Skill> findBySkillName(String name); }
