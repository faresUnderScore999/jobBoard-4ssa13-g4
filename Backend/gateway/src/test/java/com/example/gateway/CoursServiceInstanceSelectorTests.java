package com.example.gateway;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;

class CoursServiceInstanceSelectorTests {

    private final CoursServiceInstanceSelector selector = new CoursServiceInstanceSelector();

    @Test
    void selectsTheOnlyAvailableInstance() {
        ServiceInstance instance = new DefaultServiceInstance(
                "cours-1", "cours-service", "10.0.0.1", 8081, false);

        assertSame(instance, selector.select(List.of(instance)));
    }

    @Test
    void rejectsAnEmptyInstanceList() {
        assertThrows(IllegalArgumentException.class, () -> selector.select(List.of()));
    }
}
