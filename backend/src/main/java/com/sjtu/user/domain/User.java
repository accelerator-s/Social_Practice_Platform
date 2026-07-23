package com.sjtu.user.domain;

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
import java.time.LocalDate;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "student_id", unique = true, length = 32)
    private String studentId;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private UserStatus status;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(length = 32)
    private String phone;

    @Column(length = 120)
    private String college;

    @Column(name = "grade_label", length = 40)
    private String gradeLabel;

    @Column(name = "avatar_color", length = 16)
    private String avatarColor;

    @Column(name = "avatar_url", length = 200)
    private String avatarUrl;

    @Column(length = 500)
    private String bio;

    @Column(name = "profile_setup_token_hash", length = 100)
    private String profileSetupTokenHash;

    @Column(name = "profile_setup_expires_at")
    private Instant profileSetupExpiresAt;

    @Column(name = "profile_setup_completed_at")
    private Instant profileSetupCompletedAt;

    @Column(name = "status_reason", length = 200)
    private String statusReason;

    @Column(name = "status_changed_at")
    private Instant statusChangedAt;

    @Column(name = "status_changed_by")
    private Long statusChangedBy;

    @Column(name = "joined_at", nullable = false)
    private LocalDate joinedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void beforeCreate() {
        Instant now = Instant.now();
        if (joinedAt == null) joinedAt = LocalDate.now();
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

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCollege() {
        return college;
    }

    public void setCollege(String college) {
        this.college = college;
    }

    public String getGradeLabel() {
        return gradeLabel;
    }

    public void setGradeLabel(String gradeLabel) {
        this.gradeLabel = gradeLabel;
    }

    public String getAvatarColor() {
        return avatarColor;
    }

    public void setAvatarColor(String avatarColor) {
        this.avatarColor = avatarColor;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getProfileSetupTokenHash() { return profileSetupTokenHash; }
    public void setProfileSetupTokenHash(String value) { this.profileSetupTokenHash = value; }
    public Instant getProfileSetupExpiresAt() { return profileSetupExpiresAt; }
    public void setProfileSetupExpiresAt(Instant value) { this.profileSetupExpiresAt = value; }
    public Instant getProfileSetupCompletedAt() { return profileSetupCompletedAt; }
    public void setProfileSetupCompletedAt(Instant value) { this.profileSetupCompletedAt = value; }
    public String getStatusReason() { return statusReason; }
    public void setStatusReason(String value) { this.statusReason = value; }
    public Instant getStatusChangedAt() { return statusChangedAt; }
    public void setStatusChangedAt(Instant value) { this.statusChangedAt = value; }
    public Long getStatusChangedBy() { return statusChangedBy; }
    public void setStatusChangedBy(Long value) { this.statusChangedBy = value; }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public LocalDate getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDate joinedAt) {
        this.joinedAt = joinedAt;
    }
}
