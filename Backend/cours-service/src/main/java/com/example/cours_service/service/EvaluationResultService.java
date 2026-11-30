package com.example.cours_service.service;

import com.example.cours_service.dto.EvaluationResultRequest;
import com.example.cours_service.dto.EvaluationResultResponse;
import java.util.List;

public interface EvaluationResultService {

    List<EvaluationResultResponse> findAll();

    List<EvaluationResultResponse> findByEvaluationId(Long evaluationId);

    List<EvaluationResultResponse> findByChildId(Long childId);

    EvaluationResultResponse findById(Long id);

    EvaluationResultResponse create(EvaluationResultRequest request);

    EvaluationResultResponse update(Long id, EvaluationResultRequest request);

    void delete(Long id);
}
