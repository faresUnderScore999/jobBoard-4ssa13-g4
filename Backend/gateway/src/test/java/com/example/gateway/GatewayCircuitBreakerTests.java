package com.example.gateway;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(
        webEnvironment = RANDOM_PORT,
        properties = {
                "eureka.client.enabled=false",
                "eureka.client.register-with-eureka=false"
        })
class GatewayCircuitBreakerTests {

    @Value("${local.server.port}")
    private int port;

    @MockitoBean ReactiveJwtDecoder decoder;
    private WebTestClient client;

    @BeforeEach
    void setup() {
        var jwt = Jwt.withTokenValue("test-child").header("alg", "RS256").subject("child-1")
                .claim("resource_access", Map.of("gateway", Map.of("roles", List.of("child")))).build();
        when(decoder.decode("test-child")).thenReturn(Mono.just(jwt));
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void onlySelfServiceWritesReachTheUnavailableEventServerForAChild() {
        String base = "/events/registrations";
        client.get().uri(base + "/me").exchange().expectStatus().isUnauthorized();
        client.post().uri(base + "/me").headers(h -> h.setBearerAuth("test-child"))
                .exchange().expectStatus().isEqualTo(503);
        client.delete().uri(base + "/me/1").headers(h -> h.setBearerAuth("test-child"))
                .exchange().expectStatus().isEqualTo(503);
        client.post().uri(base).headers(h -> h.setBearerAuth("test-child"))
                .exchange().expectStatus().isForbidden();
        client.delete().uri(base + "/1").headers(h -> h.setBearerAuth("test-child"))
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void forwardsToFallbackWhenEventServerIsUnavailable() {
        assertFallback("/events/event-types");
    }

    @Test
    void childCanReachPersonalSessionsButCannotManageOtherPlayers() {
        String base = "/games/sessions";
        client.get().uri(base + "/me").exchange().expectStatus().isUnauthorized();
        assertFallback(base + "/me");
        assertFallback(base + "/1");
        client.post().uri(base + "/me").headers(h -> h.setBearerAuth("test-child"))
                .exchange().expectStatus().isEqualTo(503);
        client.delete().uri(base + "/me/1").headers(h -> h.setBearerAuth("test-child"))
                .exchange().expectStatus().isEqualTo(503);
        for (String path : List.of(base, "/games/games/1/sessions")) {
            client.get().uri(path).headers(h -> h.setBearerAuth("test-child"))
                    .exchange().expectStatus().isForbidden();
        }
        client.delete().uri("/games/games/1").headers(h -> h.setBearerAuth("test-child"))
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void forwardsToFallbackWhenGameServiceIsUnavailable() {
        assertFallback("/games/test");
    }

    @Test
    void forwardsToFallbackWhenConsultationServiceIsUnavailable() {
        assertFallback("/consultations/test");
    }

    @Test
    void forwardsToFallbackWhenCommunicationServiceIsUnavailable() {
        assertFallback("/communications/pictograms");
    }

    @Test
    void forwardsToFallbackWhenCoursServiceIsUnavailable() {
        assertFallback("/cours/test");
    }

    private void assertFallback(String uri) {
        client.get().uri(uri)
                .headers(h -> h.setBearerAuth("test-child"))
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.message")
                .isEqualTo("Le microservice est temporairement indisponible.");
    }
}
