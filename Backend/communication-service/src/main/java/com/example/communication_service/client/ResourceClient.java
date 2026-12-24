package com.example.communication_service.client;

import com.example.communication_service.client.RemoteDtos.ResourceDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Appel par nom Eureka (pas d'URL ni de port en dur). */
@FeignClient(name = "resource-service")
public interface ResourceClient {

    @GetMapping("/api/resources/{id}")
    ResourceDto getResource(@PathVariable("id") String id);
}
