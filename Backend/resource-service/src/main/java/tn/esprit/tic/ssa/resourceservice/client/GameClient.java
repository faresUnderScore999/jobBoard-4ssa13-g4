package tn.esprit.tic.ssa.resourceservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(name = "game-service")
public interface GameClient {

    @GetMapping("/games/ping")
    String ping();

    @GetMapping("/games/sessions")
    List<Map<String, Object>> getSessions();

    @GetMapping("/games/games/{id}")
    Map<String, Object> getGameById(
            @PathVariable("id") Long id
    );
}