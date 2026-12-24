package com.example.communication_service.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.communication_service.client.EventClient;
import feign.RequestTemplate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;

class SecurityTest {

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    private static Jwt jeton(Map<String, Object> resourceAccess) {
        return Jwt.withTokenValue("abc").header("alg", "RS256").subject("user-1")
                .claim("resource_access", resourceAccess).build();
    }

    @Test
    void lesRolesDuClientGatewayDeviennentDesRolesSpring() {
        Jwt jwt = jeton(Map.of("gateway", Map.of("roles", List.of("specialist", "parent"))));
        assertThat(SecurityConfig.authorities(jwt)).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_specialist", "ROLE_parent");
    }

    @Test
    void lesRolesDUnAutreClientSontIgnores() {
        Jwt jwt = jeton(Map.of("account", Map.of("roles", List.of("admin"))));
        assertThat(SecurityConfig.authorities(jwt)).isEmpty();
    }

    @Test
    void leJetonEstTransmisAuxAppelsFeign() {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jeton(Map.of())));
        RequestTemplate appel = new RequestTemplate();
        new TokenRelay().bearerTokenInterceptor().apply(appel);
        assertThat(appel.headers().get("Authorization")).containsExactly("Bearer abc");
    }

    @Test
    void sansUtilisateurAucunJetonNEstEnvoye() {
        RequestTemplate appel = new RequestTemplate();
        new TokenRelay().bearerTokenInterceptor().apply(appel);
        assertThat(appel.headers()).doesNotContainKey("Authorization");
    }

    @Test
    void leCheminDEventServerEstCeluiDeSonControleur() throws NoSuchMethodException {
        GetMapping mapping = EventClient.class.getMethod("getEvent", Long.class).getAnnotation(GetMapping.class);
        assertThat(mapping.value()).containsExactly("/events/events/{id}");
    }
}
