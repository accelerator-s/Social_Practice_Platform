package com.sjtu.support.metrics;

import com.sjtu.superadmin.domain.RequestMetricBucket;
import com.sjtu.superadmin.domain.VisitStat;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.superadmin.repository.VisitStatRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// 请求指标先在内存按(分钟, 路径)累积，翻分钟后由调度落库；
// p95 需要真实样本才能算，样本设上限并用水塘抽样防止大流量吃内存。
@Component
public class RequestMetricsCollector {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MAX_SAMPLES = 2048;

    private final ConcurrentHashMap<BucketKey, PathStats> live = new ConcurrentHashMap<>();
    private final RequestMetricBucketRepository metrics;
    private final VisitStatRepository visits;

    public RequestMetricsCollector(
        RequestMetricBucketRepository metrics,
        VisitStatRepository visits
    ) {
        this.metrics = metrics;
        this.visits = visits;
    }

    public void record(String path, int status, long millis) {
        Instant bucketStart = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        PathStats stats = live.computeIfAbsent(new BucketKey(bucketStart, path), key -> new PathStats());
        stats.add((int) Math.min(millis, Integer.MAX_VALUE), status >= 500);
    }

    // 只落已翻过去的分钟，当前分钟仍在累积。
    @Transactional
    public void flushCompleted() {
        flushBefore(Instant.now().truncatedTo(ChronoUnit.MINUTES));
    }

    // 测试与关机前使用：连当前分钟一起落库。
    @Transactional
    public void flushAll() {
        flushBefore(Instant.MAX);
    }

    private void flushBefore(Instant cutoff) {
        List<BucketKey> due = new ArrayList<>();
        for (BucketKey key : live.keySet()) {
            if (key.bucketStart().isBefore(cutoff)) due.add(key);
        }
        if (due.isEmpty()) return;

        Map<LocalDate, Long> visitsPerDay = new HashMap<>();
        for (BucketKey key : due) {
            PathStats stats = live.remove(key);
            if (stats == null) continue;
            PathStats.Snapshot snapshot = stats.snapshot();
            RequestMetricBucket bucket = new RequestMetricBucket();
            bucket.setBucketStart(key.bucketStart());
            bucket.setPath(key.path());
            bucket.setRequestCount(snapshot.requestCount());
            bucket.setErrorCount(snapshot.errorCount());
            bucket.setTotalMillis(snapshot.totalMillis());
            bucket.setP95Millis(snapshot.p95Millis());
            metrics.save(bucket);
            visitsPerDay.merge(
                LocalDate.ofInstant(key.bucketStart(), ZONE),
                (long) snapshot.requestCount(),
                Long::sum
            );
        }
        // 落库只发生在单个调度线程里，先查再写不会撞并发。
        visitsPerDay.forEach((day, count) -> {
            VisitStat stat = visits.findByStatDate(day).orElseGet(() -> {
                VisitStat created = new VisitStat();
                created.setStatDate(day);
                return created;
            });
            stat.setVisits(stat.getVisits() + count);
            visits.save(stat);
        });
    }

    private record BucketKey(Instant bucketStart, String path) {
    }

    private static final class PathStats {

        private int requestCount;
        private int errorCount;
        private long totalMillis;
        private final int[] samples = new int[MAX_SAMPLES];
        private int sampleSize;
        private long seen;

        synchronized void add(int millis, boolean error) {
            requestCount++;
            if (error) errorCount++;
            totalMillis += millis;
            seen++;
            if (sampleSize < MAX_SAMPLES) {
                samples[sampleSize++] = millis;
            } else {
                long slot = ThreadLocalRandom.current().nextLong(seen);
                if (slot < MAX_SAMPLES) samples[(int) slot] = millis;
            }
        }

        synchronized Snapshot snapshot() {
            int p95 = 0;
            if (sampleSize > 0) {
                int[] sorted = Arrays.copyOf(samples, sampleSize);
                Arrays.sort(sorted);
                p95 = sorted[Math.max((int) Math.ceil(sorted.length * 0.95) - 1, 0)];
            }
            return new Snapshot(requestCount, errorCount, totalMillis, p95);
        }

        record Snapshot(int requestCount, int errorCount, long totalMillis, int p95Millis) {
        }
    }
}
