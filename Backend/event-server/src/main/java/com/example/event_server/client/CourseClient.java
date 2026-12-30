package com.example.event_server.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "cours-service")
public interface CourseClient {
    @GetMapping("/cours/courses/{id}")
    Course findById(@PathVariable("id") Long id);

    record Course(Long id, String title) {}
}
