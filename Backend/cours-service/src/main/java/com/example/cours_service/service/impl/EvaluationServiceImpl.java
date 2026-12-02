package com.example.cours_service.service.impl;

import com.example.cours_service.domain.Evaluation;
import com.example.cours_service.dto.EvaluationRequest;
import com.example.cours_service.dto.EvaluationResponse;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.repository.EvaluationRepository;
import com.example.cours_service.service.EvaluationService;
import com.example.cours_service.service.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class EvaluationServiceImpl implements EvaluationService {

    private final EvaluationRepository repository;
    private final IdGenerator idGenerator;

    public EvaluationServiceImpl(EvaluationRepository repository, IdGenerator idGenerator) {
        this.repository = repository;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<EvaluationResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<EvaluationResponse> findByCourseId(Long courseId) {
        return repository.findByCourseId(courseId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public EvaluationResponse findById(Long id) {
        Evaluation evaluation = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found with id " + id));
        return toResponse(evaluation);
    }

    @Override
    public EvaluationResponse create(EvaluationRequest request) {
        Evaluation evaluation = new Evaluation();
        evaluation.setId(idGenerator.nextId("evaluations"));
        evaluation.setCourseId(request.getCourseId());
        evaluation.setTitle(request.getTitle());
        evaluation.setLevel(request.getLevel());
        return toResponse(repository.save(evaluation));
    }

    @Override
    public EvaluationResponse update(Long id, EvaluationRequest request) {
        Evaluation evaluation = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found with id " + id));
        evaluation.setCourseId(request.getCourseId());
        evaluation.setTitle(request.getTitle());
        evaluation.setLevel(request.getLevel());
        return toResponse(repository.save(evaluation));
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Evaluation not found with id " + id);
        }
        repository.deleteById(id);
    }

    private EvaluationResponse toResponse(Evaluation evaluation) {
        EvaluationResponse response = new EvaluationResponse();
        response.setId(evaluation.getId());
        response.setCourseId(evaluation.getCourseId());
        response.setTitle(evaluation.getTitle());
        response.setLevel(evaluation.getLevel());
        return response;
    }
}
