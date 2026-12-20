package com.sjtu.outcome.repository;

import com.sjtu.outcome.dto.ReviewRecordResponse;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReviewHistoryRepository {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.of("Asia/Shanghai"));
    private final JdbcTemplate jdbc;

    public ReviewHistoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void append(String kind, Long targetId, String targetName, String decision,
                       Long reviewerId, String reviewerName, Instant reviewedAt, String note) {
        append(kind, targetId, targetName, decision, reviewerId, reviewerName, reviewedAt, note, null);
    }

    public void append(String kind, Long targetId, String targetName, String decision,
                       Long reviewerId, String reviewerName, Instant reviewedAt, String note, Integer revision) {
        jdbc.update("""
            insert into review_history
                (kind, target_id, target_name, decision, reviewer_id, reviewer_name, reviewed_at, note, outcome_revision)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, kind, targetId, targetName, decision, reviewerId, reviewerName, Timestamp.from(reviewedAt), note, revision);
    }

    public List<ReviewRecordResponse> findAll() {
        return jdbc.query("select * from review_history order by reviewed_at desc, id desc", (row, index) ->
            new ReviewRecordResponse(
                "review-" + row.getLong("id"), row.getString("kind"), row.getString("target_name"),
                row.getString("decision"), row.getString("reviewer_name"),
                TIME.format(row.getTimestamp("reviewed_at").toInstant()), row.getString("note")));
    }

    public long count() {
        return jdbc.queryForObject("select count(*) from review_history", Long.class);
    }
}
