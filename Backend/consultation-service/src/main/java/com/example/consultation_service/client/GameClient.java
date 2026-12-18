package com.example.consultation_service.client;

import com.example.consultation_service.dto.GameDto;
import com.example.consultation_service.dto.SessionDto;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

// Appel de game-service par son nom Eureka
@FeignClient(name = "game-service", configuration = GameClient.SessionAuthorization.class)
public interface GameClient {

    class SessionAuthorization {
        @Bean
        RequestInterceptor sessionAuthorization() {
            return template -> {
                if ("/games/sessions".equals(template.path())
                        && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes context) {
                    String auth = context.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                    if (auth != null && auth.startsWith("Bearer ")) {
                        template.header(HttpHeaders.AUTHORIZATION, auth);
                    }
                }
            };
        }
    }

    @GetMapping("/games/sessions")
    List<SessionDto> getSessions();

    @GetMapping("/games/games")
    List<GameDto> getGames();
}