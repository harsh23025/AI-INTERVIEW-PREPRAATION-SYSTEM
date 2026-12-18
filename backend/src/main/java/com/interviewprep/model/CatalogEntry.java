package com.interviewprep.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="catalog_entries")
public class CatalogEntry extends BaseEntity {
    @Column(nullable=false,length=20) private String kind;
    @Column(nullable=false,length=100) private String name;
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

}
