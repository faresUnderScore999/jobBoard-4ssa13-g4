package tn.esprit.tic.ssa.resourceservice.client;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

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

    @GetMapping("/games/ping")
    String ping();

    @GetMapping("/games/sessions")
    List<Map<String, Object>> getSessions();

    @GetMapping("/games/games/{id}")
    Map<String, Object> getGameById(
            @PathVariable("id") Long id
    );
}