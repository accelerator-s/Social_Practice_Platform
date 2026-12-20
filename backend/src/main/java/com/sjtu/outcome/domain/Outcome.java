package com.sjtu.outcome.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "outcomes")
public class Outcome {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int revision = 1;

    public int getRevision() { return revision; }
    public void nextRevision() { revision++; }

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "submitter_id", nullable = false)
    private Long submitterId;

    @Column(nullable = false, length = 120)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OutcomeType type;

    // Legacy link fields remain readable for rows created before file uploads were introduced.
    @Column(length = 500)
    private String url;

    @Column(length = 500)
    private String cover;

    @Column(name = "resource_storage_key", length = 255)
    private String resourceStorageKey;

    @Column(name = "resource_original_name", length = 255)
    private String resourceOriginalName;

    @Column(name = "resource_media_type", length = 100)
    private String resourceMediaType;

    @Column(name = "resource_size")
    private Long resourceSize;

    @Column(name = "cover_storage_key", length = 255)
    private String coverStorageKey;

    @jakarta.persistence.ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @jakarta.persistence.JoinColumn(name = "category_id")
    private OutcomeCategory category;

    @Column(columnDefinition = "longtext")
    private String content;

    @Column(name = "document_text", columnDefinition = "longtext")
    private String documentText;

    public OutcomeCategory getCategory() { return category; }
    public void setCategory(OutcomeCategory value) { category = value; }
    public String getContent() { return content; }
    public void setContent(String value) { content = value; }
    public String getDocumentText() { return documentText; }
    public void setDocumentText(String value) { documentText = value; }

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, length = 32)
    private OutcomeReviewStatus reviewStatus;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewer_id")
    private Long reviewerId;

    @Column(name = "review_note", length = 500)
    private String reviewNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void beforeCreate() {
        Instant now = Instant.now();
        if (reviewStatus == null) reviewStatus = OutcomeReviewStatus.PENDING;
        if (submittedAt == null) submittedAt = now;
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void beforeUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Long getSubmitterId() {
        return submitterId;
    }

    public void setSubmitterId(Long submitterId) {
        this.submitterId = submitterId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public OutcomeType getType() {
        return type;
    }

    public void setType(OutcomeType type) {
        this.type = type;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
    }

    public String getResourceStorageKey() {
        return resourceStorageKey;
    }

    public void setResourceStorageKey(String resourceStorageKey) {
        this.resourceStorageKey = resourceStorageKey;
    }

    public String getResourceOriginalName() {
        return resourceOriginalName;
    }

    public void setResourceOriginalName(String resourceOriginalName) {
        this.resourceOriginalName = resourceOriginalName;
    }

    public String getResourceMediaType() {
        return resourceMediaType;
    }

    public void setResourceMediaType(String resourceMediaType) {
        this.resourceMediaType = resourceMediaType;
    }

    public Long getResourceSize() {
        return resourceSize;
    }

    public void setResourceSize(Long resourceSize) {
        this.resourceSize = resourceSize;
    }

    public String getCoverStorageKey() {
        return coverStorageKey;
    }

    public void setCoverStorageKey(String coverStorageKey) {
        this.coverStorageKey = coverStorageKey;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public OutcomeReviewStatus getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(OutcomeReviewStatus reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
