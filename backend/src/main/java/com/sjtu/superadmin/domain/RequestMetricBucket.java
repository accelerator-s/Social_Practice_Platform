package com.sjtu.superadmin.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

// 每分钟每个归一化路径一行，由采集器落库后不再修改。
@Entity
@Table(name = "request_metrics")
public class RequestMetricBucket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bucket_start", nullable = false)
    private Instant bucketStart;

    @Column(name = "path", nullable = false, length = 120)
    private String path;

    @Column(name = "request_count", nullable = false)
    private int requestCount;

    @Column(name = "error_count", nullable = false)
    private int errorCount;

    @Column(name = "total_millis", nullable = false)
    private long totalMillis;

    @Column(name = "p95_millis", nullable = false)
    private int p95Millis;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Instant getBucketStart() {
        return bucketStart;
    }

    public void setBucketStart(Instant bucketStart) {
        this.bucketStart = bucketStart;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public int getRequestCount() {
        return requestCount;
    }

    public void setRequestCount(int requestCount) {
        this.requestCount = requestCount;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public void setErrorCount(int errorCount) {
        this.errorCount = errorCount;
    }

    public long getTotalMillis() {
        return totalMillis;
    }

    public void setTotalMillis(long totalMillis) {
        this.totalMillis = totalMillis;
    }

    public int getP95Millis() {
        return p95Millis;
    }

    public void setP95Millis(int p95Millis) {
        this.p95Millis = p95Millis;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
