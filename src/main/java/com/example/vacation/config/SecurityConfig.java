package com.example.vacation.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * Main security configuration for the application.
 * Configures JWT validation, Role-Based Access Control (RBAC), and H2 Console access.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Enables the use of @PreAuthorize on Controller methods
public class SecurityConfig {

    @Value("${app.security.jwt-secret}")
    private String jwtSecret;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // Disable CSRF as we are using Stateless JWTs
                .csrf(csrf -> csrf.disable())

                // Ensure no session is created on the server
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // Role-Based endpoint protection
                        .requestMatchers("/worker/**").hasRole("WORKER")
                        .requestMatchers("/admin/**").hasRole("MANAGER")
                        .requestMatchers("/actuator/**").permitAll() // Allows anyone to see them
                        // Permit access to H2 Console for development
                        .requestMatchers("/h2-console/**").permitAll()

                        // All other requests require a valid JWT
                        .anyRequest().authenticated()
                )

                // Required to allow the H2 Console (which uses frames) to load in the browser
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))

                // Configure the app to act as an OAuth2 Resource Server using JWTs
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );

        return http.build();
    }

    /**
     * Decodes and validates the incoming JWT using the secret key defined in properties.
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        SecretKey secretKey = new SecretKeySpec(jwtSecret.getBytes(), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(secretKey).build();
    }

    /**
     * Maps JWT claims to Spring Security Authorities.
     * By default, Spring looks for "scope" or "scp". This overrides it to look for "roles".
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter grantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();

        // Tells Spring to look for a claim named "roles" in the JWT payload
        grantedAuthoritiesConverter.setAuthoritiesClaimName("roles");

        // Since your DataSeeder inserts "ROLE_WORKER", we set prefix to empty string.
        // If your JWT has "WORKER", set this to "ROLE_"
        grantedAuthoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(grantedAuthoritiesConverter);
        return jwtAuthenticationConverter;
    }
}