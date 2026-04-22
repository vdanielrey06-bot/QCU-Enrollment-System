package com.qcu.enrollment.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Security configuration.
 *
 * DEVELOPMENT MODE: All /api/** endpoints are currently open (no auth required).
 * This lets you test from Live Server (port 5500) immediately.
 *
 * BEFORE GOING TO PRODUCTION:
 *   1. Replace permitAll() with proper role-based rules.
 *   2. Add JWT filter (spring-boot-starter-oauth2-resource-server
 *      or a custom OncePerRequestFilter).
 *   3. Replace the CORS allowedOrigins with your real front-end domain.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // ── CORS: allow the VS Code Live Server origin ────────
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // ── CSRF: disabled because we use stateless REST ──────
            .csrf(AbstractHttpConfigurer::disable)

            // ── Session: stateless (REST API) ─────────────────────
            .sessionManagement(sm ->
                sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // ── Authorization: open for development ───────────────
            // TODO: replace with .requestMatchers("/api/students/**").hasRole("PROFESSOR")
            //       etc. once JWT is wired
            .authorizeHttpRequests(auth ->
                auth.anyRequest().permitAll());

        return http.build();
    }

    /**
     * BCrypt password encoder – used when hashing user passwords.
     * Wire into an AuthService to hash on registration and verify on login.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * CORS policy – allow requests from the front-end dev servers.
     * Add your deployed front-end URL here before going to production.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(List.of(
            "http://localhost:5500",   // VS Code Live Server
            "http://127.0.0.1:5500",
            "http://localhost:3000",   // React / Vite dev server (future)
            "http://localhost:5173"
        ));

        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
