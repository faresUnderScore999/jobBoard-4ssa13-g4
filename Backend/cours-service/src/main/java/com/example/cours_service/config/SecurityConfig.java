package com.example.cours_service.config;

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

// cours-service vérifie lui-même le jeton Keycloak (même principe que consultation-service)
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // suivi d'un enfant : jamais sans jeton
                        .requestMatchers("/cours/children/**")
                        .hasAnyRole("admin", "specialist", "educator", "parent")
                        // valider un cours lit les sessions de jeu, réservées à admin et specialist
                        .requestMatchers(HttpMethod.POST, "/cours/course-assignments/{id}/validate",
                                "/cours/demo/game-unlock")
                        .hasAnyRole("admin", "specialist")
                        // public : catalogue, santé (healthcheck Docker), instance (load balancing)
                        .requestMatchers(HttpMethod.GET, "/cours/courses", "/cours/courses/**", "/cours/whoami",
                                "/actuator/**", "/health").permitAll()
                        // event, resource et communication appellent ces lectures sans jeton
                        .requestMatchers(HttpMethod.GET, "/cours/competences/by-child",
                                "/cours/course-assignments/by-child", "/cours/evaluation-results/by-child",
                                "/cours/evaluations/{id}").permitAll()
                        // les listes complètes contiennent les données de tous les enfants
                        .requestMatchers(HttpMethod.GET, "/cours/**")
                        .hasAnyRole("admin", "specialist", "educator", "parent")
                        .requestMatchers(HttpMethod.DELETE, "/cours/**").hasAnyRole("admin", "specialist")
                        .requestMatchers("/cours/**").hasAnyRole("admin", "specialist", "educator")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    // resource_access.gateway.roles (Keycloak) -> ROLE_xxx (Spring)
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
