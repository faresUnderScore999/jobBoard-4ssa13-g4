package com.example.cours_service.service;

import com.example.cours_service.dto.QuestionRequest;
import com.example.cours_service.dto.QuestionResponse;
import java.util.List;

public interface QuestionService {

    List<QuestionResponse> findAll();

    List<QuestionResponse> findByEvaluationId(Long evaluationId);

    QuestionResponse findById(Long id);

    QuestionResponse create(QuestionRequest request);

    QuestionResponse update(Long id, QuestionRequest request);

    void delete(Long id);
}
