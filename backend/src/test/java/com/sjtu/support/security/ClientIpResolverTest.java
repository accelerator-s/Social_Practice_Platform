package com.sjtu.support.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.support.config.ClientIpProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

    @Test
    void usesRemoteAddrWhenForwardedHeaderNotTrusted() {
        ClientIpResolver resolver = new ClientIpResolver(new ClientIpProperties(false, "X-Forwarded-For"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        request.addHeader("X-Forwarded-For", "1.2.3.4");

        assertThat(resolver.resolve(request)).isEqualTo("10.0.0.1");
    }

    @Test
    void usesLeftmostForwardedHopWhenTrusted() {
        ClientIpResolver resolver = new ClientIpResolver(new ClientIpProperties(true, "X-Forwarded-For"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        request.addHeader("X-Forwarded-For", "1.2.3.4, 5.6.7.8");

        assertThat(resolver.resolve(request)).isEqualTo("1.2.3.4");
    }

    @Test
    void fallsBackToRemoteAddrWhenTrustedButHeaderMissing() {
        ClientIpResolver resolver = new ClientIpResolver(new ClientIpProperties(true, "X-Forwarded-For"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");

        assertThat(resolver.resolve(request)).isEqualTo("10.0.0.1");
    }

    @Test
    void defaultsHeaderNameWhenBlank() {
        ClientIpProperties properties = new ClientIpProperties(true, " ");
        assertThat(properties.headerName()).isEqualTo("X-Forwarded-For");
    }
}
