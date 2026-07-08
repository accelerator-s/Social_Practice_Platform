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

// 高德 Web 服务代理：前端 JSAPI 通过 serviceHost 把服务请求打到这里，
// 由后端追加安全密钥再转发到高德，密钥不下发浏览器。
@RestController
@RequestMapping("/api/amap")
public class AmapProxyController {

    private static final String PREFIX = "/api/amap";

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

        StringBuilder url = new StringBuilder(properties.restHost()).append(path).append("?");
        if (query != null && !query.isBlank()) {
            url.append(query).append("&");
        }
        url.append("jscode=").append(jscode);

        return restClient.get().uri(URI.create(url.toString())).exchange((req, res) -> {
            byte[] body = res.getBody().readAllBytes();
            MediaType contentType = res.getHeaders().getContentType();
            return ResponseEntity.status(res.getStatusCode())
                .contentType(contentType != null ? contentType : MediaType.APPLICATION_JSON)
                .body(body);
        });
    }
}
