package com.example.consultation_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;
import java.util.Map;

// consultation-service devient un "resource server" : il vérifie le jeton Keycloak
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // public : santé (healthcheck Docker), Swagger, instance (load balancing)
                        .requestMatchers("/actuator/**", "/v3/api-docs/**", "/swagger-ui/**",
                                "/swagger-ui.html", "/consultations/instance").permitAll()
                        // suivi de l'enfant (S2, S3, S4) : personnel uniquement
                        .requestMatchers("/consultations/children/**").hasAnyRole("admin", "specialist")
                        // notes de suivi (A3) : spécialiste ou admin
                        .requestMatchers(HttpMethod.POST, "/consultations/appointments/{id}/notes")
                        .hasAnyRole("admin", "specialist")
                        // créer un spécialiste / une disponibilité : admin
                        .requestMatchers(HttpMethod.POST, "/consultations/specialists/**").hasRole("admin")
                        // suppression : admin
                        .requestMatchers(HttpMethod.DELETE, "/consultations/**").hasRole("admin")
                        // le reste (RDV, statut A1/A2, lecture) : parent, spécialiste, admin
                        .requestMatchers("/consultations/**").hasAnyRole("admin", "specialist", "parent")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    // Conversion des rôles Keycloak (resource_access.gateway.roles) en rôles Spring (ROLE_xxx)
    private JwtAuthenticationConverter keycloakRoles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if (!(jwt.getClaim("resource_access") instanceof Map<?, ?> access)
                    || !(access.get("gateway") instanceof Map<?, ?> client)
                    || !(client.get("roles") instanceof List<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .filter(String.class::isInstance)
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });
        return converter;
    }
}