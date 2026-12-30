package com.example.event_server.client;

import java.util.List;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "consultation-service")
public interface ConsultationClient {
    @GetMapping("/consultations/specialists")
    List<Specialist> specialists(@RequestHeader("Authorization") String authorization);

    record Specialist(UUID id, String firstName, String lastName, String specialty, List<String> modes) {}
}
