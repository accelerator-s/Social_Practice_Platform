package com.sjtu.support.security;

import com.sjtu.support.config.ClientIpProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

// 解析真实客户端 IP。默认只用连接对端地址（getRemoteAddr），避免被伪造的转发头污染限流；
// 仅在明确处于可信反代之后（trust-forwarded-header=true 且反代覆盖 XFF）时，才取转发头最左一跳。
@Component
public class ClientIpResolver {

    private final ClientIpProperties properties;

    public ClientIpResolver(ClientIpProperties properties) {
        this.properties = properties;
    }

    public String resolve(HttpServletRequest request) {
        if (properties.trustForwardedHeader()) {
            String header = request.getHeader(properties.headerName());
            if (header != null && !header.isBlank()) {
                return header.split(",", 2)[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
