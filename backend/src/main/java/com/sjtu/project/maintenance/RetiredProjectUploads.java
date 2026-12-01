package com.sjtu.project.maintenance;

import com.sjtu.support.config.UploadProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// 数据迁移先记下待删附件。清理失败保留任务，下次启动继续处理。
@Component
public class RetiredProjectUploads implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final UploadProperties uploads;

    public RetiredProjectUploads(JdbcTemplate jdbc, UploadProperties uploads) {
        this.jdbc = jdbc;
        this.uploads = uploads;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        List<Long> ids = jdbc.queryForList("select project_id from retired_project_uploads", Long.class);
        Path root = Path.of(uploads.dir()).toAbsolutePath().normalize();
        for (Long id : ids) {
            for (String folder : List.of("project-covers", "project-content", "location-images")) {
                Path directory = root.resolve(folder);
                if (!Files.isDirectory(directory) || Files.isSymbolicLink(directory)) continue;
                try (var files = Files.newDirectoryStream(directory, id + "-*.jpg")) {
                    for (Path file : files) {
                        String url = "/uploads/" + folder + "/" + file.getFileName();
                        if (!isReferenced(url)) Files.deleteIfExists(file);
                    }
                }
            }
            jdbc.update("delete from retired_project_uploads where project_id = ?", id);
        }
        Path privateRoot = Path.of(uploads.privateDir()).toAbsolutePath().normalize().resolve("outcomes");
        for (String key : jdbc.queryForList("select storage_key from retired_outcome_uploads", String.class)) {
            Path file = privateRoot.resolve(key).normalize();
            if (!file.getParent().equals(privateRoot)) throw new IllegalStateException("Invalid retired upload path");
            Integer references = jdbc.queryForObject(
                "select count(*) from outcomes where resource_storage_key = ? or cover_storage_key = ?", Integer.class, key, key);
            if (references == 0) Files.deleteIfExists(file);
            jdbc.update("delete from retired_outcome_uploads where storage_key = ?", key);
        }
    }

    private boolean isReferenced(String url) {
        return jdbc.queryForObject("""
            select (
              (select count(*) from projects where cover = ? or content_markdown like ? or display_text like ?)
              + (select count(*) from project_image_assets where url = ?)
              + (select count(*) from project_locations where image = ?)
              + (select count(*) from outcomes where url = ? or cover = ?)
            )
            """, Integer.class, url, "%" + url + "%", "%" + url + "%", url, url, url, url) > 0;
    }
}
