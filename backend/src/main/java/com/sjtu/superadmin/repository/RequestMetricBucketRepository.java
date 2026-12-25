package com.sjtu.superadmin.repository;

import com.sjtu.superadmin.domain.RequestMetricBucket;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequestMetricBucketRepository extends JpaRepository<RequestMetricBucket, Long> {

    @Query("select max(m.bucketStart) from RequestMetricBucket m")
    Instant findLatestBucketStart();

    @Query("select coalesce(sum(m.requestCount), 0) from RequestMetricBucket m where m.bucketStart = :bucket")
    long sumRequestsAt(@Param("bucket") Instant bucket);

    @Query("select coalesce(sum(m.requestCount), 0) from RequestMetricBucket m where m.bucketStart >= :cutoff")
    long sumRequestsSince(@Param("cutoff") Instant cutoff);

    @Query("select coalesce(sum(m.errorCount), 0) from RequestMetricBucket m where m.bucketStart >= :cutoff")
    long sumErrorsSince(@Param("cutoff") Instant cutoff);

    // 分钟粒度聚合后在服务层按小时汇总，避免依赖数据库的日期函数方言。
    @Query("""
        select m.bucketStart, sum(m.requestCount), sum(m.errorCount)
        from RequestMetricBucket m
        where m.bucketStart >= :cutoff
        group by m.bucketStart
        """)
    List<Object[]> sumRequestsAndErrorsGroupedByBucket(@Param("cutoff") Instant cutoff);

    @Query("""
        select m.path, sum(m.requestCount), sum(m.errorCount), max(m.p95Millis)
        from RequestMetricBucket m
        where m.bucketStart >= :cutoff
        group by m.path
        order by sum(m.requestCount) desc, m.path asc
        """)
    List<Object[]> aggregateByPathSince(@Param("cutoff") Instant cutoff);

    long deleteByBucketStartBefore(Instant cutoff);
}
