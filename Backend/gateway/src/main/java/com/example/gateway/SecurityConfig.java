package com.example.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/eureka/**").permitAll()
                        .pathMatchers(HttpMethod.POST, "/events/registrations/me")
                            .hasAnyRole("admin", "specialist", "educator", "parent", "child")
                        .pathMatchers(HttpMethod.DELETE, "/events/registrations/me/{id}")
                            .hasAnyRole("admin", "specialist", "educator", "parent", "child")
                        .pathMatchers(HttpMethod.GET, "/events/**").hasAnyRole("admin", "specialist", "educator", "parent", "child")
                        .pathMatchers("/events/**").hasAnyRole("admin", "specialist")
                        .pathMatchers(HttpMethod.GET, "/games/sessions/me", "/games/sessions/{id}")
                            .hasAnyRole("admin", "specialist", "educator", "parent", "child")
                        .pathMatchers(HttpMethod.POST, "/games/sessions/me")
                            .hasAnyRole("admin", "specialist", "educator", "parent", "child")
                        .pathMatchers(HttpMethod.DELETE, "/games/sessions/me/{id}")
                            .hasAnyRole("admin", "specialist", "educator", "parent", "child")
                        .pathMatchers("/games/sessions", "/games/sessions/**", "/games/games/{id}/sessions")
                            .hasAnyRole("admin", "specialist")
                        .pathMatchers(HttpMethod.DELETE, "/games/games/{id}").hasAnyRole("admin", "specialist")

                        .pathMatchers(HttpMethod.POST,
                                "/api/resources/consultations")
                        .hasRole("child")

                        .pathMatchers(
                                "/api/resources/learning-plan/**",
                                "/api/resources/pedagogical-report/**",
                                "/api/resources/evaluation-recommendations/**")
                        .hasRole("admin")

                        .pathMatchers(HttpMethod.GET,
                                "/api/resources",
                                "/api/resources/**",
                                "/api/categories",
                                "/api/categories/**",
                                "/api/tags",
                                "/api/tags/**")
                        .hasAnyRole("admin", "specialist",
                                "educator", "parent", "child")

                        .pathMatchers(
                                "/api/resources",
                                "/api/resources/**",
                                "/api/categories",
                                "/api/categories/**",
                                "/api/tags",
                                "/api/tags/**")
                        .hasAnyRole("admin", "specialist")
                        .anyExchange().permitAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter()))
                )
                .build();
    }

    @Bean
    public ReactiveJwtAuthenticationConverter jwtConverter() {
        var converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess == null || !(resourceAccess.get("gateway") instanceof Map<?, ?> clientMap)) {
                return Flux.empty();
            }
            Object rolesObj = clientMap.get("roles");
            if (!(rolesObj instanceof List<?> roles)) {
                return Flux.empty();
            }
            return Flux.fromIterable(roles)
                    .map(String::valueOf)
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role));
        });
        return converter;
    }
}