package com.example.cours_service.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class InstanceController {

    @GetMapping("/whoami")
    public Map<String, String> whoami(
            @Value("${eureka.instance.instance-id:inconnu}") String id) {
        return Map.of("instance", id);
    }
}