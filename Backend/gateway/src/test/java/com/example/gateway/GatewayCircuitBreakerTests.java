package com.example.gateway;

import org.junit.jupiter.api.Test;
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

    @Test
    void forwardsToFallbackWhenEventServerIsUnavailable() {
        assertFallback("/events/event-types");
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
    void forwardsToFallbackWhenCoursServiceIsUnavailable() {
        assertFallback("/cours/test");
    }

    private void assertFallback(String uri) {
        WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build()
                .get()
                .uri(uri)
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.message")
                .isEqualTo("Le microservice est temporairement indisponible.");
    }
}
