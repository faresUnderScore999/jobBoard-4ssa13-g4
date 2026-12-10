package com.example.consultation_service.client;

import com.example.consultation_service.dto.CompetenceDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

// Appel de cours-service par son nom Eureka (pas d'URL ni de port en dur)
@FeignClient(name = "cours-service")
public interface CoursClient {

    @GetMapping("/cours/competences/by-child")
    List<CompetenceDto> getCompetencesByChild(@RequestParam("childId") Long childId);
}