package com.sjtu.support.metrics;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// 排在安全过滤链之前，被安全层拒掉的 401/403 请求也要计入指标。
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestMetricsFilter extends OncePerRequestFilter {

    private final RequestMetricsCollector collector;

    public RequestMetricsFilter(RequestMetricsCollector collector) {
        this.collector = collector;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        long startNanos = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            String uri = request.getRequestURI();
            if (uri.startsWith("/api/")) {
                long millis = (System.nanoTime() - startNanos) / 1_000_000;
                collector.record(normalizePath(uri), response.getStatus(), millis);
            }
        }
    }

    // 数字路径段归一为 {id}，避免按具体资源 id 撑爆路径基数。
    static String normalizePath(String uri) {
        String[] segments = uri.split("/");
        StringBuilder normalized = new StringBuilder();
        for (String segment : segments) {
            if (segment.isEmpty()) continue;
            normalized.append('/');
            normalized.append(isNumeric(segment) ? "{id}" : segment);
        }
        String path = normalized.toString();
        return path.length() > 120 ? path.substring(0, 120) : path;
    }

    private static boolean isNumeric(String segment) {
        for (int i = 0; i < segment.length(); i++) {
            if (!Character.isDigit(segment.charAt(i))) return false;
        }
        return !segment.isEmpty();
    }
}
