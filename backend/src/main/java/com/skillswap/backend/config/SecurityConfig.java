package com.skillswap.backend.config;

import com.skillswap.backend.service.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Who may call which address (NFR-5). The server checks the role on every call, not only the screen.
 *   not logged in, or a wrong or expired token  -> 401 {"message":"Please log in first."}
 *   logged in, but the role may not do this      -> 403 {"message":"You are not allowed to do this."}
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/auth/**", "/api/departments", "/error").permitAll()
                // Only the administrator moderates (FR-20, FR-21)
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // Only students have credits and certificates, and only students report (FR-16, FR-17, FR-19)
                .requestMatchers("/api/reports", "/api/reports/**",
                                 "/api/credits", "/api/credits/**",
                                 "/api/certificates", "/api/certificates/**").hasRole("STUDENT")
                // Every other address needs a login, whatever the role
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint(notLoggedIn())
                .accessDeniedHandler(wrongRole()))
            .addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** 401: no token, or the token is wrong or expired. */
    private static AuthenticationEntryPoint notLoggedIn() {
        return (request, response, e) ->
                writeMessage(response, HttpStatus.UNAUTHORIZED, "Please log in first.");
    }

    /** 403: logged in, but this role may not do it (for example a student on /api/admin). */
    private static AccessDeniedHandler wrongRole() {
        return (request, response, e) ->
                writeMessage(response, HttpStatus.FORBIDDEN, "You are not allowed to do this.");
    }

    /** The same body as every other error of the API: { "message": "..." } */
    private static void writeMessage(HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }

    // Lets the Angular app (http://localhost:4200) call the backend
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
