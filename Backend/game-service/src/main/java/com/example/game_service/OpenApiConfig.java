package com.example.game_service;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI gameServiceOpenAPI() {
        Server localServer = new Server();
        localServer.setUrl("http://localhost:8080");
        localServer.setDescription("Local development server");

        return new OpenAPI()
                .servers(List.of(localServer))
                .info(new Info()
                        .title("Game Service API")
                        .description("""
                                AutismCare Game Service microservice.

                                Manages mini-games, game levels, play sessions, and rewards for children.
                                All endpoints are prefixed with `/games`.
                                """)
                        .version("1.0.0"));
    }
}