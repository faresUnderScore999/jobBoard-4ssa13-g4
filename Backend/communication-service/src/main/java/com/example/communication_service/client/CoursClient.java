package com.example.communication_service.client;

import com.example.communication_service.client.RemoteDtos.CompetenceDto;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "cours-service")
public interface CoursClient {

    @GetMapping("/cours/competences/by-child")
    List<CompetenceDto> competencesOfChild(@RequestParam("childId") Long childId);
}
