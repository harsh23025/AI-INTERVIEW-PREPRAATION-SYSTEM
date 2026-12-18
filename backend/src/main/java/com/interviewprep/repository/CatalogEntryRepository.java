package com.interviewprep.repository;
import com.interviewprep.model.CatalogEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CatalogEntryRepository extends JpaRepository<CatalogEntry,Long> { List<CatalogEntry> findByKindOrderByName(String kind); boolean existsByKindAndName(String kind,String name); }
