package com.example.communication_service.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Propagation du jeton de l'utilisateur connecté :
 * - synchrone : en-tête Authorization des appels Feign (sinon les autres services répondent 401) ;
 * - asynchrone : en-tête Authorization des messages RabbitMQ (voir CommunicationEventPublisher).
 */
@Configuration
public class TokenRelay {

    /** "Bearer <jeton>" de l'utilisateur connecté, ou null s'il n'y en a pas. */
    public static String currentBearer() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth instanceof JwtAuthenticationToken jwt ? "Bearer " + jwt.getToken().getTokenValue() : null;
    }

    @Bean
    RequestInterceptor bearerTokenInterceptor() {
        return template -> {
            String bearer = currentBearer();
            if (bearer != null) {
                template.header(HttpHeaders.AUTHORIZATION, bearer);
            }
        };
    }
}
