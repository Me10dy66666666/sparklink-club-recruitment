package com.sparklink.recruit.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparklink.recruit.dto.AuthDtos.MessageView;
import com.sparklink.recruit.security.AppUserDetailsService;
import com.sparklink.recruit.security.ErrorResponseWriter;
import com.sparklink.recruit.service.AuthService;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AppUserDetailsService userDetailsService,
                                                   PasswordEncoder passwordEncoder, AuthService authService,
                                                   ErrorResponseWriter errorWriter, ObjectMapper objectMapper) throws Exception {
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider();
        authenticationProvider.setUserDetailsService(userDetailsService);
        authenticationProvider.setPasswordEncoder(passwordEncoder);

        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfRequestHandler.setCsrfRequestAttributeName("_csrf");

        http
                .authenticationProvider(authenticationProvider)
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfRequestHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/app.js", "/styles.css", "/error.css", "/favicon.svg", "/robots.txt",
                                "/health").permitAll()
                        .requestMatchers("/api/auth/csrf", "/api/auth/register", "/api/auth/login", "/api/auth/logout",
                                "/api/auth/session").permitAll()
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers("/api/meta", "/api/ai/ask").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/clubs", "/api/clubs/**", "/api/recruitments", "/api/recruitments/**")
                        .permitAll()
                        .requestMatchers("/api/admin/**").hasRole("CLUB_ADMIN")
                        .requestMatchers("/api/applications/**").hasRole("STUDENT")
                        .anyRequest().permitAll())
                .formLogin(form -> form
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler((request, response, authentication) -> {
                            response.setStatus(HttpStatus.OK.value());
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(response.getWriter(), authService.getUserView(authentication.getName()));
                        })
                        .failureHandler((request, response, exception) -> errorWriter.write(response, HttpStatus.UNAUTHORIZED,
                                "BAD_CREDENTIALS", "用户名或密码不正确", request.getRequestURI()))
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            response.setStatus(HttpStatus.OK.value());
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(response.getWriter(), new MessageView("已退出登录"));
                        }))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, exception) -> errorWriter.write(response,
                                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录后再操作", request.getRequestURI()))
                        .accessDeniedHandler((request, response, exception) -> {
                            boolean csrfIssue = exception instanceof InvalidCsrfTokenException
                                    || exception instanceof MissingCsrfTokenException;
                            errorWriter.write(response, HttpStatus.FORBIDDEN,
                                    csrfIssue ? "CSRF_INVALID" : "FORBIDDEN",
                                    csrfIssue ? "页面安全令牌已失效，请刷新后重试" : "当前账号无权执行该操作",
                                    request.getRequestURI());
                        }))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .headers(headers -> headers
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
                                        + "connect-src 'self'; font-src 'self'; base-uri 'self'; form-action 'self'; "
                                        + "frame-ancestors 'none'")));
        return http.build();
    }
}
