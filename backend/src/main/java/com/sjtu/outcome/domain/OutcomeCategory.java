package com.sjtu.outcome.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "outcome_categories")
public class OutcomeCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "project_id", nullable = false)
    private Long projectId;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(length = 2000)
    private String description;
    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long value) { projectId = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }
}
