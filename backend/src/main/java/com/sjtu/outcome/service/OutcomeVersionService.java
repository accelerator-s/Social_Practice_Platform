package com.sjtu.outcome.service;

import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.notification.service.ReviewerNotificationService;
import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OutcomeVersionService {
    private final JdbcTemplate jdbc;
    private final OutcomeRepository outcomes;
    private final ProjectAccessService access;
    private final PermissionService permissions;
    private final OutcomeFileStorageService files;
    private final ProjectRepository projects;
    private final ReviewerNotificationService reviewerNotifications;

    public OutcomeVersionService(JdbcTemplate jdbc, OutcomeRepository outcomes, ProjectAccessService access,
                                 PermissionService permissions, OutcomeFileStorageService files,
                                 ProjectRepository projects, ReviewerNotificationService reviewerNotifications) {
        this.jdbc = jdbc;
        this.outcomes = outcomes;
        this.access = access;
        this.permissions = permissions;
        this.files = files;
        this.projects = projects;
        this.reviewerNotifications = reviewerNotifications;
    }

    WorkspaceOutcomeResponse save(Outcome o, Long userId, Integer source) {
        outcomes.saveAndFlush(o);
        jdbc.update("""
            insert into outcome_versions (outcome_id, revision, restored_from, submitted_at, title, type,
                description, category_name, content, document_text, url, cover, resource_storage_key,
                cover_storage_key, resource_original_name, resource_media_type, resource_size)
            select o.id, o.revision, ?, o.submitted_at, o.title, o.type, o.description, c.name,
                o.content, o.document_text, o.url, o.cover, o.resource_storage_key, o.cover_storage_key,
                o.resource_original_name, o.resource_media_type, o.resource_size
            from outcomes o left join outcome_categories c on o.category_id = c.id where o.id = ?
            """, source, o.getId());
        // 首次提交、驳回后重提和恢复旧版本都会进入待审；按成果版本号区分待审核提醒。
        if (o.getReviewStatus() == OutcomeReviewStatus.PENDING) {
            String projectName = projects.findById(o.getProjectId()).map(Project::getName).orElse("");
            reviewerNotifications.notifyReviewers(
                PermissionKeys.OUTCOME_REVIEW,
                NotificationType.OUTCOME,
                NotificationTemplates.OUTCOME_REVIEW_PENDING,
                Map.of("projectName", projectName, "outcomeTitle", o.getTitle()),
                "outcome",
                o.getId(),
                "outcome-review-pending:" + o.getId() + ":" + o.getRevision()
            );
        }
        return WorkspaceOutcomeResponse.from(o, userId);
    }

    WorkspaceOutcomeResponse resubmit(Outcome o, Long userId, Integer source) {
        o.nextRevision();
        o.setReviewStatus(OutcomeReviewStatus.PENDING);
        o.setSubmittedAt(Instant.now());
        o.setReviewedAt(null);
        o.setReviewerId(null);
        o.setReviewNote(null);
        return save(o, userId, source);
    }

    private void authorize(AuthenticatedUser user, Long id) {
        permissions.requireAuthenticated(user);
        Outcome o = outcomes.findById(id).orElseThrow(OutcomeVersionService::missing);
        if (!permissions.isAdmin(user) && !access.isParticipant(o.getProjectId(), user.id())) throw missing();
    }

    public record Entry(int revision, Integer restoredFrom, String title, String type, String categoryName,
                        Instant submittedAt, String status, String reviewNote, Instant reviewedAt, String reviewId) {}

    public List<Entry> history(AuthenticatedUser user, Long id) {
        authorize(user, id);
        return jdbc.query("""
            select v.revision, v.restored_from, v.title, v.type, v.category_name, v.submitted_at,
                   h.id, h.decision, h.note, h.reviewed_at
            from outcome_versions v left join review_history h on h.id = (
                select max(r.id) from review_history r where r.kind = 'outcome'
                and r.target_id = v.outcome_id and r.outcome_revision = v.revision)
            where v.outcome_id = ? order by v.revision desc
            """, (rs, i) -> new Entry(rs.getInt(1), rs.getObject(2, Integer.class), rs.getString(3),
                OutcomeType.valueOf(rs.getString(4)).apiValue(), rs.getString(5), rs.getTimestamp(6).toInstant(),
                rs.getObject(7) == null ? "pending" : rs.getString(8), rs.getString(9),
                rs.getTimestamp(10) == null ? null : rs.getTimestamp(10).toInstant(),
                rs.getObject(7) == null ? null : "review-" + rs.getLong(7)), id);
    }

    public record Detail(String id, String title, String type, String description, String content,
                         String documentText, String url, String cover, String originalFileName,
                         String mediaType, Long fileSize) {}

    public Detail detail(AuthenticatedUser user, Long id, int revision) {
        authorize(user, id);
        Outcome o = snapshot(id, revision);
        String path = "/api/outcomes/" + id + "/versions/" + revision;
        return new Detail(id + "-" + revision, o.getTitle(), o.getType().apiValue(), o.getDescription(),
            o.getContent(), o.getDocumentText(), o.getResourceStorageKey() == null ? o.getUrl() : path + "/resource",
            o.getCoverStorageKey() == null ? o.getCover() : path + "/cover",
            o.getResourceOriginalName(), o.getResourceMediaType(), o.getResourceSize());
    }

    public OutcomeFileAccessService.Download download(AuthenticatedUser user, Long id, int revision, boolean cover) {
        authorize(user, id);
        Outcome o = snapshot(id, revision);
        String mime = cover ? "image/jpeg" : o.getResourceMediaType();
        var resource = files.open(cover ? o.getCoverStorageKey() : o.getResourceStorageKey());
        try {
            return new OutcomeFileAccessService.Download(resource, mime,
                cover ? "cover.jpg" : o.getResourceOriginalName(), resource.contentLength(),
                !mime.startsWith("image/") && !mime.startsWith("video/"));
        } catch (java.io.IOException e) { throw missing(); }
    }

    @Transactional
    public WorkspaceOutcomeResponse restore(AuthenticatedUser user, Long projectId, Long id, int revision, int expected) {
        permissions.requirePermission(user, PermissionKeys.OUTCOME_CREATE_OWN);
        access.requireApproved(access.requireParticipant(projectId, user.id()));
        Outcome o = outcomes.findByIdAndProjectIdAndSubmitterIdForUpdate(id, projectId, user.id())
            .orElseThrow(OutcomeVersionService::missing);
        if (o.getReviewStatus() != OutcomeReviewStatus.REJECTED || expected != o.getRevision() || revision >= expected)
            throw new BusinessException(HttpStatus.CONFLICT, "OUTCOME_VERSION_CONFLICT", "仅能在驳回后恢复更早版本，请刷新后重试");
        Outcome source = snapshot(id, revision);
        if (source.getResourceStorageKey() != null) files.open(source.getResourceStorageKey());
        if (source.getCoverStorageKey() != null) files.open(source.getCoverStorageKey());
        // 分类由负责人独立维护，恢复时保留现有归类。
        o.setTitle(source.getTitle());
        o.setType(source.getType());
        o.setDescription(source.getDescription());
        o.setContent(source.getContent());
        o.setDocumentText(source.getDocumentText());
        o.setUrl(source.getUrl());
        o.setCover(source.getCover());
        o.setResourceStorageKey(source.getResourceStorageKey());
        o.setCoverStorageKey(source.getCoverStorageKey());
        o.setResourceOriginalName(source.getResourceOriginalName());
        o.setResourceMediaType(source.getResourceMediaType());
        o.setResourceSize(source.getResourceSize());
        return resubmit(o, user.id(), revision);
    }

    private Outcome snapshot(Long id, int revision) {
        return jdbc.query("select * from outcome_versions where outcome_id = ? and revision = ?", (rs, i) -> {
            Outcome o = new Outcome();
            o.setTitle(rs.getString("title"));
            o.setType(OutcomeType.valueOf(rs.getString("type")));
            o.setDescription(rs.getString("description"));
            o.setContent(rs.getString("content"));
            o.setDocumentText(rs.getString("document_text"));
            o.setUrl(rs.getString("url"));
            o.setCover(rs.getString("cover"));
            o.setResourceStorageKey(rs.getString("resource_storage_key"));
            o.setCoverStorageKey(rs.getString("cover_storage_key"));
            o.setResourceOriginalName(rs.getString("resource_original_name"));
            o.setResourceMediaType(rs.getString("resource_media_type"));
            o.setResourceSize(rs.getObject("resource_size", Long.class));
            return o;
        }, id, revision).stream().findFirst().orElseThrow(OutcomeVersionService::missing);
    }

    private static BusinessException missing() {
        return new BusinessException(HttpStatus.NOT_FOUND, "VERSION_NOT_FOUND", "成果版本不存在");
    }
}
