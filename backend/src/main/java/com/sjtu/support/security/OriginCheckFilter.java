package com.sjtu.support.security;

import com.sjtu.support.config.OriginCheckProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// CSRF 纵深防御：对会改数据的 /api 请求校验 Origin/Referer 是否在白名单内。
// 合法来源只认配置白名单这一处，不信任任何客户端可伪造的转发头。
@Component
public class OriginCheckFilter extends OncePerRequestFilter {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final OriginCheckProperties properties;

    public OriginCheckFilter(OriginCheckProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        if (!shouldCheck(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (hasText(origin)) {
            if (!isAllowedOrigin(origin)) {
                writeForbidden(response);
                return;
            }
            filterChain.doFilter(request, response);
            return;
        }

        String referer = request.getHeader(HttpHeaders.REFERER);
        if (hasText(referer) && !isAllowedOrigin(referer)) {
            writeForbidden(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean shouldCheck(HttpServletRequest request) {
        if (!properties.enabled()) return false;
        if (SAFE_METHODS.contains(request.getMethod().toUpperCase(Locale.ROOT))) return false;

        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        String path = contextPath == null || contextPath.isBlank()
            ? uri
            : uri.substring(contextPath.length());
        return path.equals("/api") || path.startsWith("/api/");
    }

    private boolean isAllowedOrigin(String value) {
        return normalizeOrigin(value)
            .map(origin -> allowedOrigins().contains(origin))
            .orElse(false);
    }

    private Set<String> allowedOrigins() {
        return properties.allowedOrigins()
            .stream()
            .filter(this::hasText)
            .map(this::normalizeOrigin)
            .flatMap(Optional::stream)
            .collect(Collectors.toUnmodifiableSet());
    }

    private Optional<String> normalizeOrigin(String value) {
        if (!hasText(value)) return Optional.empty();
        try {
            URI uri = URI.create(value.trim());
            if (!hasText(uri.getScheme()) || !hasText(uri.getHost())) return Optional.empty();

            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            if (isDefaultPort(scheme, port)) {
                return Optional.of(scheme + "://" + host);
            }
            return Optional.of(scheme + "://" + host + ":" + port);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private boolean isDefaultPort(String scheme, int port) {
        return port == -1
            || ("http".equalsIgnoreCase(scheme) && port == 80)
            || ("https".equalsIgnoreCase(scheme) && port == 443);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void writeForbidden(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"FORBIDDEN\",\"message\":\"请求来源不被允许\"}");
    }
}
