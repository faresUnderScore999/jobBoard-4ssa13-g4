package tn.esprit.tic.ssa.resourceservice.config;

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
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if (jwt.getSubject() == null
                    || jwt.getSubject().isBlank()
                    || !(jwt.getClaim("resource_access")
                    instanceof Map<?, ?> access)
                    || !(access.get("gateway")
                    instanceof Map<?, ?> client)
                    || !(client.get("roles")
                    instanceof List<?> roles)) {

                return List.of();
            }

            return roles.stream()
                    .filter(String.class::isInstance)
                    .<GrantedAuthority>map(role ->
                            new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });

        return http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/resources/consultations")
                        .hasRole("child")

                        .requestMatchers(
                                "/api/resources/learning-plan/**",
                                "/api/resources/pedagogical-report/**",
                                "/api/resources/evaluation-recommendations/**")
                        .hasRole("admin")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/resources/**",
                                "/api/categories/**",
                                "/api/tags/**")
                        .hasAnyRole("admin", "specialist",
                                "educator", "parent", "child")

                        .requestMatchers(
                                "/api/resources/**",
                                "/api/categories/**",
                                "/api/tags/**")
                        .hasAnyRole("admin", "specialist")

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(converter)))

                .build();
    }
}