package com.example.gateway;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;

class GameServiceLeastConnectionsSelectorTests {

    private final GameServiceLeastConnectionsSelector selector = new GameServiceLeastConnectionsSelector();

    @Test
    void selectsTheLeastBusyInstanceAndReleasesCompletedRequests() {
        ServiceInstance first = new DefaultServiceInstance(
                "game-1", "game-service", "10.0.0.1", 8081, false);
        ServiceInstance second = new DefaultServiceInstance(
                "game-2", "game-service", "10.0.0.2", 8082, false);

        assertSame(first, selector.selectAndAcquire(List.of(first), "client"));
        assertSame(second, selector.selectAndAcquire(List.of(first, second), "client"));

        selector.release(URI.create("http://10.0.0.1:8081"));

        assertSame(first, selector.selectAndAcquire(List.of(first, second), "client"));
    }

    @Test
    void rejectsAnEmptyInstanceList() {
        assertThrows(IllegalArgumentException.class, () -> selector.selectAndAcquire(List.of(), "client"));
    }
}
