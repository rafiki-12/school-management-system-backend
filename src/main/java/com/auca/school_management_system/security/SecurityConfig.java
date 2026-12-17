package com.auca.school_management_system.security;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.auca.school_management_system.repository.AuthSessionRepository;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService noInteractiveLoginUsers() {
        return username -> {
            throw new UsernameNotFoundException("Use the bearer-token login endpoint");
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            AuthSessionRepository sessions,
            SessionTokenService tokens,
            CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(org.springframework.http.HttpStatus.UNAUTHORIZED.value());
                            response.setContentType(org.springframework.http.MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write("{\"error\":\"Authentication required\"}");
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.POST,
                                "/api/auth/login", "/api/auth/bootstrap-admin").permitAll()
                        .requestMatchers("/api/auth/**").authenticated()
                        .requestMatchers("/api/users/**").hasRole("ADMIN")
                        .requestMatchers("/api/academic/me", "/api/academic/assignments/*/completion")
                                .hasRole("STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/academic/offerings", "/api/academic/groups",
                                "/api/academic/assignments")
                                .hasAnyRole("ADMIN", "TEACHER", "STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/subjects/all", "/api/classrooms/all", "/api/classrooms/free")
                                .hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers("/api/academic/**").hasRole("ADMIN")
                        .requestMatchers("/api/exams/me").hasRole("STUDENT")
                        .requestMatchers("/api/students/me", "/api/grades/me")
                                .hasRole("STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/dashboard/summary")
                                .hasAnyRole("ADMIN", "STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/academic/offerings", "/api/academic/groups", "/api/academic/assignments")
                                .hasAnyRole("ADMIN", "TEACHER", "STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/exams/all", "/api/exams/by-status", "/api/exams/between",
                                "/api/exams/stats/by-status", "/api/exams/page", "/api/exams/{id}")
                                .hasAnyRole("ADMIN", "TEACHER", "STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/grades/all", "/api/grades/student/{regNumber}")
                                .hasAnyRole("ADMIN", "TEACHER", "STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/attendance")
                                .hasAnyRole("ADMIN", "TEACHER", "STUDENT")
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/students/{id}")
                                .hasAnyRole("ADMIN", "TEACHER", "STUDENT")
                        .requestMatchers("/api/attendance/me")
                                .hasAnyRole("STUDENT", "TEACHER", "ADMIN")
                        .requestMatchers("/api/teachers/me").hasRole("TEACHER")
                        .requestMatchers("/api/students/of-teacher/**").hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers("/api/attendance/**", "/api/grades/**", "/api/exams/**")
                                .hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .anyRequest().permitAll())
                .addFilterBefore(new BearerSessionFilter(sessions, tokens), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).toList());
        cors.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "Accept"));
        cors.setExposedHeaders(java.util.List.of("Authorization"));
        cors.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
