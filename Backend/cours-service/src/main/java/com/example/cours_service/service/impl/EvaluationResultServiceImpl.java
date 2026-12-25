package com.example.cours_service.service.impl;

import com.example.cours_service.domain.Competence;
import com.example.cours_service.domain.EvaluationResult;
import com.example.cours_service.dto.EvaluationResultRequest;
import com.example.cours_service.dto.EvaluationResultResponse;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.repository.CompetenceRepository;
import com.example.cours_service.messaging.EventPublisher;
import com.example.cours_service.repository.EvaluationRepository;
import com.example.cours_service.repository.EvaluationResultRepository;
import com.example.cours_service.service.CompetenceProgressService;
import com.example.cours_service.service.EvaluationResultService;
import com.example.cours_service.service.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class EvaluationResultServiceImpl implements EvaluationResultService {

    private static final Logger log = LoggerFactory.getLogger(EvaluationResultServiceImpl.class);

    private final EvaluationResultRepository resultRepository;
    private final CompetenceRepository competenceRepository;
    private final IdGenerator idGenerator;
    private final EvaluationRepository evaluationRepository;
    private final CompetenceProgressService progressService;
    private final EventPublisher eventPublisher;

    public EvaluationResultServiceImpl(EvaluationResultRepository resultRepository,
                                       CompetenceRepository competenceRepository,
                                       IdGenerator idGenerator,
                                       EvaluationRepository evaluationRepository,
                                       CompetenceProgressService progressService,
                                       EventPublisher eventPublisher) {
        this.evaluationRepository = evaluationRepository;
        this.progressService = progressService;
        this.eventPublisher = eventPublisher;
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

        // A1 : resource-service recommande des ressources selon le score
        evaluationRepository.findById(saved.getEvaluationId()).ifPresentOrElse(
                evaluation -> eventPublisher.publishEvaluationCompleted(saved, evaluation.getCourseId()),
                () -> log.warn("Evaluation {} introuvable : evaluation.completed non publié", saved.getEvaluationId()));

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
        // enregistre la maîtrise et publie competence.level.changed si le palier change
        progressService.changeMastery(competence, result.getScore());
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
