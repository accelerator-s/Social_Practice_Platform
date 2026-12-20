package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.outcome.service.OutcomeFileStorageService.StoredFile;
import com.sjtu.support.exception.BusinessException;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class OutcomeFingerprintService {
    private final JdbcTemplate jdbc;
    private final OutcomeFileStorageService files;

    public OutcomeFingerprintService(JdbcTemplate jdbc, OutcomeFileStorageService files) {
        this.jdbc = jdbc;
        this.files = files;
    }

    // 图片归一化会改变字节，在转码前计算原文件摘要。
    private String digest(MultipartFile file) {
        try (var stream = file.getInputStream()) {
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[65536];
            int n;
            while ((n = stream.read(buffer)) != -1) hash.update(buffer, 0, n);
            return HexFormat.of().formatHex(hash.digest());
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "OUTCOME_READ_FAILED", "文件读取失败，请重新选择");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public StoredFile store(Outcome outcome, OutcomeType type, MultipartFile file) {
        String hash = digest(file);
        var existing = jdbc.query("""
            select f.outcome_id, f.storage_key, o.title from outcome_fingerprints f
            join outcomes o on o.id = f.outcome_id where f.project_id = ? and f.sha256 = ?
            """, (rs, i) -> new Match(rs.getLong(1), rs.getString(2), rs.getString(3)), outcome.getProjectId(), hash);
        if (!existing.isEmpty()) {
            Match match = existing.getFirst();
            if (!outcome.getId().equals(match.id())) throw duplicate("本项目的《" + match.title() + "》已使用相同文件");
            // 同一成果可以引用自己的历史附件，仍须符合本次类型。
            var previous = jdbc.query("""
                select resource_original_name, resource_media_type, resource_size, document_text
                from outcome_versions where outcome_id = ? and resource_storage_key = ? and type = ?
                order by revision desc limit 1
                """, (rs, i) -> new StoredFile(match.key(), rs.getString(1), rs.getString(2),
                    rs.getLong(3), rs.getString(4)), outcome.getId(), match.key(), type.name());
            if (previous.isEmpty()) throw duplicate("该文件与原成果类型不符");
            files.open(match.key());
            return previous.getFirst();
        }
        StoredFile stored = files.storeResource(outcome.getId(), type, file);
        cleanupOnRollback(stored.storageKey());
        try {
            jdbc.update("insert into outcome_fingerprints(project_id, sha256, outcome_id, storage_key) values (?,?,?,?)",
                outcome.getProjectId(), hash, outcome.getId(), stored.storageKey());
        } catch (DuplicateKeyException e) {
            throw duplicate("本项目已提交相同文件，请刷新成果列表");
        }
        return stored;
    }

    private static BusinessException duplicate(String message) {
        return new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_OUTCOME_FILE", message);
    }

    private record Match(long id, String key, String title) {}

    void cleanupOnRollback(String key) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) files.delete(key);
            }
        });
    }
}
