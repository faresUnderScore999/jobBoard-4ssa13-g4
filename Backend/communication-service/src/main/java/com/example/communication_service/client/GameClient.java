package com.example.communication_service.client;

import com.example.communication_service.client.RemoteDtos.GameSessionDto;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Le jeton Keycloak est ajouté par TokenRelay, comme pour tous les clients Feign. */
@FeignClient(name = "game-service")
public interface GameClient {

    /** game-service ne filtre pas encore par enfant : le filtrage est fait côté communication-service. */
    @GetMapping("/games/sessions")
    List<GameSessionDto> allSessions();
}
