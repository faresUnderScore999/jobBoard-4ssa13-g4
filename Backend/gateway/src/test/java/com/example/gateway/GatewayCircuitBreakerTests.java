package com.example.gateway;

import java.time.Duration;

import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Autowired
    private TimeLimiterRegistry timeLimiterRegistry;

    @Test
    void authServiceCircuitBreakerAllowsDatabaseWorkToComplete() {
        assertEquals(
                Duration.ofSeconds(10),
                timeLimiterRegistry.timeLimiter("authUserServiceCircuitBreaker")
                        .getTimeLimiterConfig()
                        .getTimeoutDuration());
    }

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
