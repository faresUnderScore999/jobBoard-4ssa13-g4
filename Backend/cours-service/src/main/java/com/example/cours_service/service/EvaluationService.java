package com.example.cours_service.service;

import com.example.cours_service.dto.EvaluationRequest;
import com.example.cours_service.dto.EvaluationResponse;
import java.util.List;

public interface EvaluationService {

    List<EvaluationResponse> findAll();

    List<EvaluationResponse> findByCourseId(Long courseId);

    EvaluationResponse findById(Long id);

    EvaluationResponse create(EvaluationRequest request);

    EvaluationResponse update(Long id, EvaluationRequest request);

    void delete(Long id);
}
