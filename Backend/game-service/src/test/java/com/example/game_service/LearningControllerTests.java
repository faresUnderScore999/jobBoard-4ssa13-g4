package com.example.game_service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "eureka.client.enabled=false")
class LearningControllerTests {
    static HttpServer server;
    @MockitoBean JwtDecoder decoder;
    MockMvc mvc;

    @DynamicPropertySource
    static void upstreams(DynamicPropertyRegistry properties) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String token = exchange.getRequestHeaders().getFirst("Authorization");
            String body = switch (exchange.getRequestURI().toString()) {
                case "/cours/courses" -> token == null ? """
                        [{"id":1,"ageMin":5,"ageMax":9,"title":"Shapes","resourceIds":[2]},
                         {"id":2,"ageMin":12,"ageMax":14,"title":"Algebra"}]
                        """ : null;
                case "/api/resources?type=EXERCISE" -> "Bearer child".equals(token) ? """
                        [{"id":"abc","ageMin":9,"ageMax":10,"title":"Match","type":"EXERCISE"},
                         {"id":"def","ageMin":2,"ageMax":4,"title":"Colors","type":"EXERCISE"}]
                        """ : null;
                default -> null;
            };
            try (exchange) {
                if (body == null) {
                    exchange.sendResponseHeaders(500, -1);
                    return;
                }
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
        for (String name : List.of("cours-service", "resource-service")) {
            properties.add("spring.cloud.openfeign.client.config." + name + ".url",
                    () -> "http://127.0.0.1:" + server.getAddress().getPort());
        }
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @BeforeEach
    void setup(@Autowired WebApplicationContext context, @Autowired FilterChainProxy security) {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @Test
    void documentsCatalogsAndExerciseAuthentication() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/games/courses'].get.responses['200'].content.*.schema.type")
                        .value(org.hamcrest.Matchers.hasItem("array")))
                .andExpect(jsonPath("$.paths['/games/courses'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/games/exercises'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/games/exercises'].get.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/games/exercises'].get.responses['503']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/games/courses", "/games/exercises"})
    void requiresAuthenticationAndHandlesResourceFailure(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        for (String token : List.of("child", "unavailable")) {
            when(decoder.decode(token)).thenReturn(Jwt.withTokenValue(token).header("alg", "RS256")
                    .subject("alice").claim("resource_access", Map.of("gateway", Map.of("roles", List.of("child"))))
                    .build());
        }
        mvc.perform(get(path).header("Authorization", "Bearer unavailable"))
                .andExpect(status().isServiceUnavailable());
        var response = mvc.perform(get(path).header("Authorization", "Bearer child"))
                .andExpect(status().isOk());
        if (path.equals("/games/courses")) {
            response.andExpect(jsonPath("$[0].title").value("Shapes"))
                    .andExpect(jsonPath("$[0].suggestedExercises").value(org.hamcrest.Matchers.contains("Match")))
                    .andExpect(jsonPath("$[1].suggestedExercises").isEmpty());
        } else {
            response.andExpect(jsonPath("$[0].id").value("abc"))
                    .andExpect(jsonPath("$[0].suggestedCourses").value(org.hamcrest.Matchers.contains("Shapes")))
                    .andExpect(jsonPath("$[1].suggestedCourses").isEmpty());
        }
    }
}
