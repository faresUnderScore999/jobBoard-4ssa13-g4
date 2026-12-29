package com.example.game_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "resource-service")
public interface ResourceClient {
    record Exercise(String id, String title, String description, String level, int ageMin, int ageMax) {}

    @GetMapping("/api/resources")
    List<Exercise> resources(@RequestParam("type") String type,
                             @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);
}
