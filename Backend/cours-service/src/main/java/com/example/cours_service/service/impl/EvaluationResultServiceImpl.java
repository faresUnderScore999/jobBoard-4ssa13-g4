package com.example.cours_service.service.impl;

import com.example.cours_service.domain.Competence;
import com.example.cours_service.domain.EvaluationResult;
import com.example.cours_service.dto.EvaluationResultRequest;
import com.example.cours_service.dto.EvaluationResultResponse;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.repository.CompetenceRepository;
import com.example.cours_service.repository.EvaluationResultRepository;
import com.example.cours_service.service.EvaluationResultService;
import com.example.cours_service.service.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class EvaluationResultServiceImpl implements EvaluationResultService {

    private final EvaluationResultRepository resultRepository;
    private final CompetenceRepository competenceRepository;
    private final IdGenerator idGenerator;

    public EvaluationResultServiceImpl(EvaluationResultRepository resultRepository,
                                       CompetenceRepository competenceRepository,
                                       IdGenerator idGenerator) {
        this.resultRepository = resultRepository;
        this.competenceRepository = competenceRepository;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<EvaluationResultResponse> findAll() {
        return resultRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<EvaluationResultResponse> findByEvaluationId(Long evaluationId) {
        return resultRepository.findByEvaluationId(evaluationId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<EvaluationResultResponse> findByChildId(Long childId) {
        return resultRepository.findByChildId(childId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public EvaluationResultResponse findById(Long id) {
        EvaluationResult result = resultRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("EvaluationResult not found with id " + id));
        return toResponse(result);
    }

    @Override
    public EvaluationResultResponse create(EvaluationResultRequest request) {
        EvaluationResult result = new EvaluationResult();
        result.setId(idGenerator.nextId("evaluation_results"));
        result.setEvaluationId(request.getEvaluationId());
        result.setChildId(request.getChildId());
        result.setScore(request.getScore());
        result.setDate(request.getDate());
        result.setCompetenceId(request.getCompetenceId());
        EvaluationResult saved = resultRepository.save(result);

        // Business rule: EvaluationResult 1 -> 1 Competence : met à jour
        updateCompetenceMastery(saved);

        return toResponse(saved);
    }

    @Override
    public EvaluationResultResponse update(Long id, EvaluationResultRequest request) {
        EvaluationResult result = resultRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("EvaluationResult not found with id " + id));
        result.setEvaluationId(request.getEvaluationId());
        result.setChildId(request.getChildId());
        result.setScore(request.getScore());
        result.setDate(request.getDate());
        result.setCompetenceId(request.getCompetenceId());
        EvaluationResult saved = resultRepository.save(result);

        updateCompetenceMastery(saved);

        return toResponse(saved);
    }

    @Override
    public void delete(Long id) {
        if (!resultRepository.existsById(id)) {
            throw new ResourceNotFoundException("EvaluationResult not found with id " + id);
        }
        resultRepository.deleteById(id);
    }

    /**
     * Business rule: when an EvaluationResult is persisted, the linked Competence
     * mastery is refreshed from the score (clamped between 0 and 100).
     */
    private void updateCompetenceMastery(EvaluationResult result) {
        if (result.getCompetenceId() == null) {
            return;
        }
        Competence competence = competenceRepository.findById(result.getCompetenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Competence not found with id " + result.getCompetenceId()));
        competence.setChildId(result.getChildId());
        competence.setName(competence.getName());
        competence.setMastery(clamp(result.getScore()));
        competenceRepository.save(competence);
    }

    private int clamp(int value) {
        if (value < 0) return 0;
        if (value > 100) return 100;
        return value;
    }

    private EvaluationResultResponse toResponse(EvaluationResult result) {
        EvaluationResultResponse response = new EvaluationResultResponse();
        response.setId(result.getId());
        response.setEvaluationId(result.getEvaluationId());
        response.setChildId(result.getChildId());
        response.setScore(result.getScore());
        response.setDate(result.getDate());
        response.setCompetenceId(result.getCompetenceId());
        return response;
    }
}
