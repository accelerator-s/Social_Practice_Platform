package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.project.maintenance.RetiredProjectUploads;
import com.sjtu.support.config.UploadProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import org.flywaydb.core.Flyway;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

class RetiredProjectUploadsTest {
    @TempDir Path directory;

    @Test
    void migrationDeletesOnlyServerDraftsAndExclusiveAttachments() throws Exception {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:retire_drafts;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        Flyway.configure().dataSource(source).target("24").load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(source);
        jdbc.update("""
            insert into users (id, name, email, password_hash, role, status, joined_at, created_at, updated_at)
            values (1, 'owner', 'owner@example.test', 'hash', 'STUDENT', 'ACTIVE', current_date, current_timestamp, current_timestamp)
            """);
        for (int id = 1; id <= 2; id++) {
            jdbc.update("""
                insert into projects (id, name, owner_id, review_status, stage, created_at, updated_at)
                values (?, 'project', 1, ?, 'ONGOING', current_timestamp, current_timestamp)
                """, id, id == 1 ? "DRAFT" : "APPROVED");
        }
        jdbc.update("update projects set content_markdown = '![shared](/uploads/project-content/1-shared.jpg)' where id = 2");
        jdbc.update("insert into project_image_assets (project_id, url, created_at) values (1, '/uploads/project-content/1-exclusive.jpg', current_timestamp)");
        Path publicRoot = directory.resolve("public");
        Path images = Files.createDirectories(publicRoot.resolve("project-content"));
        Path exclusive = Files.writeString(images.resolve("1-exclusive.jpg"), "exclusive");
        Path shared = Files.writeString(images.resolve("1-shared.jpg"), "shared");
        Path other = Files.writeString(images.resolve("2-other.jpg"), "other");
        Flyway.configure().dataSource(source).load().migrate();
        assertThat(jdbc.queryForList("select id from projects", Long.class)).containsExactly(2L);
        assertThat(jdbc.queryForObject("select count(*) from project_image_assets", Integer.class)).isZero();
        var cleaner = new RetiredProjectUploads(jdbc, new UploadProperties(publicRoot.toString(), directory.resolve("private").toString()));
        cleaner.run(null);
        cleaner.run(null);
        assertThat(exclusive).doesNotExist();
        assertThat(shared).exists();
        assertThat(other).exists();
        assertThat(jdbc.queryForObject("select count(*) from retired_project_uploads", Integer.class)).isZero();
    }
}
