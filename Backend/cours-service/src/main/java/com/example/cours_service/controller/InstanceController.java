package com.example.cours_service.controller;

import org.springframework.cloud.client.serviceregistry.Registration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// montre quelle instance répond (test du load balancing)
@RestController
public class InstanceController {

    private final Registration registration;

    public InstanceController(Registration registration) {
        this.registration = registration;
    }

    @GetMapping("/cours/whoami")
    public Map<String, String> whoami() {
        return Map.of("instance", registration.getInstanceId());
    }
}
