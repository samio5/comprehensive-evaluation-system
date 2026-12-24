package com.sam.evaluation.config;

import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.JwtAuthenticationFilter;
import com.sam.evaluation.security.JwtUtil;
import com.sam.evaluation.security.RestAuthHandlers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Spring Security setup: stateless JWT authentication, public login endpoint, everything else
 * requires a valid token. {@code @EnableMethodSecurity} allows role checks with {@code @PreAuthorize}.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Address of the React development server. */
    private static final String FRONTEND_ORIGIN = "http://localhost:5173";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtUtil jwtUtil,
                                                   SysUserMapper sysUserMapper,
                                                   RestAuthHandlers authHandlers) throws Exception {
        http
                // CSRF protection is for cookie sessions; this API uses a token header instead.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Checked here as well as with @PreAuthorize, so non-admins are refused
                        // before the request body is even validated.
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/review/batch-confirm").hasRole("ADVISOR")
                        .requestMatchers("/api/review", "/api/review/**").hasAnyRole("CLASS_REP", "ADVISOR")
                        .requestMatchers("/api/score-entry", "/api/score-entry/**").hasAnyRole("ADVISOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/score-results/recalculate").hasAnyRole("ADVISOR", "ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authHandlers)
                        .accessDeniedHandler(authHandlers))
                .addFilterBefore(new JwtAuthenticationFilter(jwtUtil, sysUserMapper),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Lets the frontend dev server call the API from another port. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(FRONTEND_ORIGIN));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
