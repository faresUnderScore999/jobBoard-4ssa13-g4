package com.example.communication_service.client;

import com.example.communication_service.client.RemoteDtos.GameSessionDto;
import java.util.List;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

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

    /** game-service ne filtre pas encore par enfant : le filtrage est fait côté communication-service. */
    @GetMapping("/games/sessions")
    List<GameSessionDto> allSessions();
}
