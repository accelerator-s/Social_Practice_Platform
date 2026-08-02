package com.sjtu.project.domain;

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
@Table(name = "projects")
public class Project {

    public static final int DEFAULT_MEMBER_LIMIT = 50;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String summary;

    @Column(length = 60)
    private String province;

    private Integer adcode;

    @Column(length = 60)
    private String city;

    @Column(name = "city_adcode")
    private Integer cityAdcode;

    @Column(name = "centroid_lng")
    private Double centroidLng;

    @Column(name = "centroid_lat")
    private Double centroidLat;

    @Column(nullable = false)
    private int category;

    @Column(name = "category_name", length = 60)
    private String categoryName;

    @Column(name = "pencil_color", length = 16)
    private String pencilColor;

    @Column(name = "paper_color", length = 16)
    private String paperColor;

    @Column(name = "camera_rotation_y")
    private Double cameraRotationY;

    @Column(name = "camera_rotation_x")
    private Double cameraRotationX;

    @Column(name = "camera_elevation")
    private Double cameraElevation;

    @Column(length = 300)
    private String cover;

    @Column(name = "content_markdown", columnDefinition = "longtext")
    private String contentMarkdown;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(length = 120)
    private String school;

    @Column(name = "schedule_json", columnDefinition = "longtext")
    private String scheduleJson;

    @Column(name = "outcomes_plan_json", columnDefinition = "longtext")
    private String outcomesPlanJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, length = 32)
    private ProjectReviewStatus reviewStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ProjectStage stage;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewer_id")
    private Long reviewerId;

    @Column(name = "review_note", length = 500)
    private String reviewNote;

    @Column(name = "has_results", nullable = false)
    private boolean hasResults;

    @Column(name = "has_registration", nullable = false)
    private boolean hasRegistration;

    @Column(name = "member_recruitment_enabled", nullable = false)
    private boolean memberRecruitmentEnabled;

    @Column(name = "member_limit", nullable = false)
    private int memberLimit = DEFAULT_MEMBER_LIMIT;

    @Enumerated(EnumType.STRING)
    @Column(name = "listing_status", nullable = false, length = 32)
    private ProjectListingStatus listingStatus;

    @Column(name = "on_homepage", nullable = false)
    private boolean onHomepage;

    @Column(name = "display_title", length = 120)
    private String displayTitle;

    @Column(name = "display_summary", length = 500)
    private String displaySummary;

    @Column(name = "display_text", columnDefinition = "longtext")
    private String displayText;

    @Column(name = "display_image_id", length = 64)
    private String displayImageId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void beforeCreate() {
        Instant now = Instant.now();
        if (reviewStatus == null) reviewStatus = ProjectReviewStatus.DRAFT;
        if (stage == null) stage = ProjectStage.ONGOING;
        if (listingStatus == null) listingStatus = ProjectListingStatus.ONLINE;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getProvince() {
        return province;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public Integer getAdcode() {
        return adcode;
    }

    public void setAdcode(Integer adcode) {
        this.adcode = adcode;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public Integer getCityAdcode() {
        return cityAdcode;
    }

    public void setCityAdcode(Integer cityAdcode) {
        this.cityAdcode = cityAdcode;
    }

    public Double getCentroidLng() {
        return centroidLng;
    }

    public void setCentroidLng(Double centroidLng) {
        this.centroidLng = centroidLng;
    }

    public Double getCentroidLat() {
        return centroidLat;
    }

    public void setCentroidLat(Double centroidLat) {
        this.centroidLat = centroidLat;
    }

    public int getCategory() {
        return category;
    }

    public void setCategory(int category) {
        this.category = category;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getPencilColor() {
        return pencilColor;
    }

    public void setPencilColor(String pencilColor) {
        this.pencilColor = pencilColor;
    }

    public String getPaperColor() {
        return paperColor;
    }

    public void setPaperColor(String paperColor) {
        this.paperColor = paperColor;
    }

    public Double getCameraRotationY() {
        return cameraRotationY;
    }

    public void setCameraRotationY(Double cameraRotationY) {
        this.cameraRotationY = cameraRotationY;
    }

    public Double getCameraRotationX() {
        return cameraRotationX;
    }

    public void setCameraRotationX(Double cameraRotationX) {
        this.cameraRotationX = cameraRotationX;
    }

    public Double getCameraElevation() {
        return cameraElevation;
    }

    public void setCameraElevation(Double cameraElevation) {
        this.cameraElevation = cameraElevation;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
    }

    public String getContentMarkdown() {
        return contentMarkdown;
    }

    public void setContentMarkdown(String contentMarkdown) {
        this.contentMarkdown = contentMarkdown;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getSchool() {
        return school;
    }

    public void setSchool(String school) {
        this.school = school;
    }

    public String getScheduleJson() {
        return scheduleJson;
    }

    public void setScheduleJson(String scheduleJson) {
        this.scheduleJson = scheduleJson;
    }

    public String getOutcomesPlanJson() {
        return outcomesPlanJson;
    }

    public void setOutcomesPlanJson(String outcomesPlanJson) {
        this.outcomesPlanJson = outcomesPlanJson;
    }

    public ProjectReviewStatus getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(ProjectReviewStatus reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public ProjectStage getStage() {
        return stage;
    }

    public void setStage(ProjectStage stage) {
        this.stage = stage;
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

    public boolean isHasResults() {
        return hasResults;
    }

    public void setHasResults(boolean hasResults) {
        this.hasResults = hasResults;
    }

    public boolean isHasRegistration() {
        return hasRegistration;
    }

    public void setHasRegistration(boolean hasRegistration) {
        this.hasRegistration = hasRegistration;
    }

    public boolean isMemberRecruitmentEnabled() {
        return memberRecruitmentEnabled;
    }

    public void setMemberRecruitmentEnabled(boolean memberRecruitmentEnabled) {
        this.memberRecruitmentEnabled = memberRecruitmentEnabled;
    }

    public int getMemberLimit() {
        return memberLimit;
    }

    public void setMemberLimit(int memberLimit) {
        this.memberLimit = memberLimit;
    }

    public ProjectListingStatus getListingStatus() {
        return listingStatus;
    }

    public void setListingStatus(ProjectListingStatus listingStatus) {
        this.listingStatus = listingStatus;
    }

    public boolean isOnHomepage() {
        return onHomepage;
    }

    public void setOnHomepage(boolean onHomepage) {
        this.onHomepage = onHomepage;
    }

    public String getDisplayTitle() {
        return displayTitle;
    }

    public void setDisplayTitle(String displayTitle) {
        this.displayTitle = displayTitle;
    }

    public String getDisplaySummary() {
        return displaySummary;
    }

    public void setDisplaySummary(String displaySummary) {
        this.displaySummary = displaySummary;
    }

    public String getDisplayText() {
        return displayText;
    }

    public void setDisplayText(String displayText) {
        this.displayText = displayText;
    }

    public String getDisplayImageId() {
        return displayImageId;
    }

    public void setDisplayImageId(String displayImageId) {
        this.displayImageId = displayImageId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
