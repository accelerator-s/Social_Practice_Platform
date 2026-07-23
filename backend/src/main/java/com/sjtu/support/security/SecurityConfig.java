package com.sjtu.support.security;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final PathPatternRequestMatcher.Builder API = PathPatternRequestMatcher
        .withDefaults()
        .basePath("/api");

    @Bean
    SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        OriginCheckFilter originCheckFilter,
        AuthTokenFilter authTokenFilter
    ) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable);
        http.httpBasic(AbstractHttpConfigurer::disable);
        http.formLogin(AbstractHttpConfigurer::disable);
        http.logout(AbstractHttpConfigurer::disable);
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.authorizeHttpRequests(auth -> auth
            // 错误转发时安全上下文已被清空，若不放行，404/500 会被 anyRequest 拦成 401，
            // 已登录用户访问不存在的路径就会被误判为「未登录」。
            .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
            .requestMatchers(
                HttpMethod.POST,
                "/api/auth/register",
                "/api/auth/email/verify",
                "/api/auth/password/reset-request",
                "/api/auth/password/reset",
                "/api/auth/login",
                "/api/auth/logout"
            ).permitAll()
            .requestMatchers(HttpMethod.GET, "/api/account/setup").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/account/setup").permitAll()
            .requestMatchers(API.matcher(HttpMethod.GET, "/public/map/**")).permitAll()
            // 头像等上传产物公共可读；文件名为随机串不可枚举，且落盘前已由服务端重编码。
            .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
            .requestMatchers("/api/superadmin/**").hasAuthority(PermissionKeys.SUPERADMIN_ACCESS)
            .requestMatchers("/api/admin/**").hasAuthority(PermissionKeys.ADMIN_ACCESS)
            .requestMatchers("/api/account/**", "/api/me/**", "/api/registrations/**").authenticated()
            .requestMatchers("/api/workspace/**", "/api/locations/**").authenticated()
            .requestMatchers("/api/amap/**").authenticated()
            .anyRequest().authenticated()
        );
        http.exceptionHandling(exceptions -> exceptions
            .authenticationEntryPoint((request, response, ex) -> writeError(
                response,
                HttpServletResponse.SC_UNAUTHORIZED,
                "UNAUTHORIZED",
                "\u8bf7\u5148\u767b\u5f55"
            ))
            .accessDeniedHandler((request, response, ex) -> writeError(
                response,
                HttpServletResponse.SC_FORBIDDEN,
                "FORBIDDEN",
                "\u6743\u9650\u4e0d\u8db3"
            ))
        );
        http.addFilterBefore(originCheckFilter, UsernamePasswordAuthenticationFilter.class);
        http.addFilterBefore(authTokenFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService() {
        return username -> { throw new UsernameNotFoundException(username); };
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static void writeError(
        HttpServletResponse response,
        int status,
        String error,
        String message
    ) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
    }
}
