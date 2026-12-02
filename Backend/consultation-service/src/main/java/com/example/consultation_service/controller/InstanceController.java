package com.example.consultation_service.controller;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/consultations")
public class InstanceController {

    private final Environment environment;

    public InstanceController(Environment environment) {
        this.environment = environment;
    }

    // GET /api/consultations/instance -> indique quelle instance a répondu (test du load balancing)
    @GetMapping("/instance")
    public String instance() {
        return "consultation-service - port " + environment.getProperty("local.server.port");
    }
}