package com.example.event_server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;
import java.util.Map;

@Configuration
public class RegistrationSecurityConfig {
    private static final String FOLLOW_UP = "/events/events/{id}/follow-up";
    private static final String REGISTRATIONS = "/events/registrations";
    private static final String[] SELF_SERVICE_ROLES = {"admin", "specialist", "educator", "parent", "child"};

    @Bean
    SecurityFilterChain registrationSecurity(HttpSecurity http) throws Exception {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if (jwt.getSubject() == null || jwt.getSubject().isBlank()
                    || !(jwt.getClaim("resource_access") instanceof Map<?, ?> access)
                    || !(access.get("gateway") instanceof Map<?, ?> client)
                    || !(client.get("roles") instanceof List<?> roles)) {
                return List.of();
            }
            return roles.stream().filter(String.class::isInstance)
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });

        return http.securityMatcher(FOLLOW_UP, "/events/assignments/**", REGISTRATIONS, REGISTRATIONS + "/**", "/events/events/{id}/registrations")
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, FOLLOW_UP).hasAnyRole("admin", "specialist", "parent")
                        .requestMatchers(HttpMethod.GET, REGISTRATIONS + "/me", REGISTRATIONS + "/{id}")
                            .hasAnyRole(SELF_SERVICE_ROLES)
                        .requestMatchers(HttpMethod.POST, REGISTRATIONS + "/me").hasAnyRole(SELF_SERVICE_ROLES)
                        .requestMatchers(HttpMethod.DELETE, REGISTRATIONS + "/me/{id}").hasAnyRole(SELF_SERVICE_ROLES)
                        .anyRequest().hasAnyRole("admin", "specialist"))
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }
}
