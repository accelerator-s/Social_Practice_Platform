package com.sjtu.amap.controller;

import com.sjtu.amap.config.AmapProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

// 高德 JSAPI 安全模式代理：SDK 要求 serviceHost 以 _AMapService 作为一级路由，
// 由后端追加安全密钥再转发到高德，密钥不下发浏览器。
// 除 Web 服务外，自定义地图样式与矢量瓦片也走同一代理，需按子路径分流到不同上游。
@RestController
@RequestMapping("/_AMapService")
public class AmapProxyController {

    private static final String PREFIX = "/_AMapService";
    private static final MediaType JAVASCRIPT = MediaType.parseMediaType("application/javascript;charset=UTF-8");

    private final AmapProperties properties;
    private final RestClient restClient = RestClient.create();

    public AmapProxyController(AmapProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest request) {
        String path = request.getRequestURI().substring(PREFIX.length());
        String query = request.getQueryString();
        String jscode = properties.securityCode() == null ? "" : properties.securityCode();

        StringBuilder url = new StringBuilder(upstreamFor(path)).append(path).append("?");
        if (query != null && !query.isBlank()) {
            url.append(query).append("&");
        }
        url.append("jscode=").append(jscode);

        return restClient.get().uri(URI.create(url.toString())).exchange((req, res) -> {
            byte[] body = res.getBody().readAllBytes();
            MediaType contentType = responseContentType(request, res.getHeaders().getContentType());
            return ResponseEntity.status(res.getStatusCode())
                .contentType(contentType)
                .body(body);
        });
    }

    private MediaType responseContentType(HttpServletRequest request, MediaType upstreamContentType) {
        String callback = request.getParameter("callback");
        if (callback != null && !callback.isBlank()) {
            return JAVASCRIPT;
        }
        return upstreamContentType != null ? upstreamContentType : MediaType.APPLICATION_JSON;
    }

    private String upstreamFor(String path) {
        if (path.startsWith("/v4/map/styles")) {
            return properties.styleHost();
        }
        if (path.startsWith("/v3/vectormap")) {
            return properties.vectorHost();
        }
        return properties.restHost();
    }
}
