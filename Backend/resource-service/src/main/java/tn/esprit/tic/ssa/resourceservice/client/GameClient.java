package tn.esprit.tic.ssa.resourceservice.client;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import tn.esprit.tic.ssa.resourceservice.dto.GameSessionDto;

import java.util.List;
import java.util.Map;

@FeignClient(
        name = "game-service",
        configuration = GameClient.SessionAuthorization.class
)
public interface GameClient {

    class SessionAuthorization {

        @Bean
        RequestInterceptor sessionAuthorization() {

            return template -> {

                if ("/games/sessions".equals(template.path())
                        || "/games/sessions/me".equals(template.path())) {

                    var authentication = SecurityContextHolder
                            .getContext()
                            .getAuthentication();

                    if (authentication instanceof JwtAuthenticationToken token
                            && token.isAuthenticated()) {

                        template.header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token.getToken().getTokenValue()
                        );
                    }
                }
            };
        }
    }

    @GetMapping("/games/ping")
    String ping();

    @GetMapping("/games/sessions")
    List<Map<String, Object>> getSessions();

    @GetMapping("/games/sessions/me")
    List<GameSessionDto> getMySessions();

    @GetMapping("/games/games/{id}")
    Map<String, Object> getGameById(
            @PathVariable("id") Long id
    );
}