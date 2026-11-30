package com.example.cours_service.service;

import com.example.cours_service.dto.CompetenceRequest;
import com.example.cours_service.dto.CompetenceResponse;
import java.util.List;

public interface CompetenceService {

    List<CompetenceResponse> findAll();

    List<CompetenceResponse> findByChildId(Long childId);

    CompetenceResponse findById(Long id);

    CompetenceResponse create(CompetenceRequest request);

    CompetenceResponse update(Long id, CompetenceRequest request);

    void delete(Long id);
}
