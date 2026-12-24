package com.example.communication_service.config;

import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/** communication-service est un "resource server" : il vérifie lui-même le jeton Keycloak et les rôles. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] STAFF = {"admin", "specialist"};
    private static final String[] PROFESSIONALS = {"admin", "specialist", "educator"};
    private static final String[] ADULTS = {"admin", "specialist", "educator", "parent"};
    private static final String[] EVERYONE = {"admin", "specialist", "educator", "parent", "child"};

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // La première règle qui correspond s'applique : du plus précis au plus général
                .authorizeHttpRequests(auth -> auth
                        // public : santé (healthcheck Docker), Swagger, instance (load balancing)
                        .requestMatchers("/actuator/**", "/v3/api-docs/**", "/swagger-ui/**",
                                "/swagger-ui.html", "/communications/pictograms/instance").permitAll()
                        // bilan et emploi du temps : event-server et game-service les réservent aussi au personnel
                        .requestMatchers("/communications/children/**").hasAnyRole(STAFF)
                        // bibliothèque de pictogrammes : tout le monde lit, les professionnels modifient
                        .requestMatchers(HttpMethod.GET, "/communications/pictograms/**").hasAnyRole(EVERYONE)
                        .requestMatchers("/communications/pictograms/**").hasAnyRole(PROFESSIONALS)
                        // l'enfant s'exprime : il envoie une demande depuis son tableau
                        .requestMatchers(HttpMethod.POST, "/communications/boards/{id}/requests").hasAnyRole(EVERYONE)
                        // les notifications sont destinées aux adultes
                        .requestMatchers("/communications/notifications/**").hasAnyRole(ADULTS)
                        // tableaux et demandes : lecture pour tous, gestion par les adultes
                        .requestMatchers(HttpMethod.GET, "/communications/**").hasAnyRole(EVERYONE)
                        .requestMatchers("/communications/**").hasAnyRole(ADULTS)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    private static JwtAuthenticationConverter keycloakRoles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::authorities);
        return converter;
    }

    /** Rôles Keycloak (resource_access.gateway.roles) -> rôles Spring (ROLE_xxx). */
    static List<GrantedAuthority> authorities(Jwt jwt) {
        if (!(jwt.getClaim("resource_access") instanceof Map<?, ?> access)
                || !(access.get("gateway") instanceof Map<?, ?> client)
                || !(client.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .filter(String.class::isInstance)
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
