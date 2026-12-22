package com.example.consultation_service.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

// Propagation du jeton Keycloak de l'utilisateur
@Configuration
public class TokenRelay {

    // renvoie "Bearer <jeton>" de l'utilisateur connecté, ou null
    public static String currentBearer() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            return "Bearer " + jwt.getToken().getTokenValue();
        }
        return null;
    }

    // appels synchrones Feign : on ajoute le jeton
    // (game-service a déjà son propre intercepteur dans GameClient : on ne l'ajoute pas deux fois)
    @Bean
    public RequestInterceptor bearerTokenInterceptor() {
        return template -> {
            if (template.feignTarget() != null && "game-service".equals(template.feignTarget().name())) {
                return;
            }
            String bearer = currentBearer();
            if (bearer != null) {
                template.header("Authorization", bearer);
            }
        };
    }
}