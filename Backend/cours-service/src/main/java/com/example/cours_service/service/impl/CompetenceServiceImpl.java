package com.example.cours_service.service.impl;

import com.example.cours_service.domain.Competence;
import com.example.cours_service.dto.CompetenceRequest;
import com.example.cours_service.dto.CompetenceResponse;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.repository.CompetenceRepository;
import com.example.cours_service.service.CompetenceService;
import com.example.cours_service.service.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CompetenceServiceImpl implements CompetenceService {

    private final CompetenceRepository repository;
    private final IdGenerator idGenerator;

    public CompetenceServiceImpl(CompetenceRepository repository, IdGenerator idGenerator) {
        this.repository = repository;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<CompetenceResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<CompetenceResponse> findByChildId(Long childId) {
        return repository.findByChildId(childId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public CompetenceResponse findById(Long id) {
        Competence competence = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Competence not found with id " + id));
        return toResponse(competence);
    }

    @Override
    public CompetenceResponse create(CompetenceRequest request) {
        Competence competence = new Competence();
        competence.setId(idGenerator.nextId("competences"));
        competence.setChildId(request.getChildId());
        competence.setName(request.getName());
        competence.setMastery(request.getMastery());
        return toResponse(repository.save(competence));
    }

    @Override
    public CompetenceResponse update(Long id, CompetenceRequest request) {
        Competence competence = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Competence not found with id " + id));
        competence.setChildId(request.getChildId());
        competence.setName(request.getName());
        competence.setMastery(request.getMastery());
        return toResponse(repository.save(competence));
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Competence not found with id " + id);
        }
        repository.deleteById(id);
    }

    private CompetenceResponse toResponse(Competence competence) {
        CompetenceResponse response = new CompetenceResponse();
        response.setId(competence.getId());
        response.setChildId(competence.getChildId());
        response.setName(competence.getName());
        response.setMastery(competence.getMastery());
        return response;
    }
}
