package com.example.cours_service.service.impl;

import com.example.cours_service.domain.Question;
import com.example.cours_service.dto.QuestionRequest;
import com.example.cours_service.dto.QuestionResponse;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.repository.QuestionRepository;
import com.example.cours_service.service.QuestionService;
import com.example.cours_service.service.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository repository;
    private final IdGenerator idGenerator;

    public QuestionServiceImpl(QuestionRepository repository, IdGenerator idGenerator) {
        this.repository = repository;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<QuestionResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<QuestionResponse> findByEvaluationId(Long evaluationId) {
        return repository.findByEvaluationId(evaluationId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public QuestionResponse findById(Long id) {
        Question question = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id " + id));
        return toResponse(question);
    }

    @Override
    public QuestionResponse create(QuestionRequest request) {
        Question question = new Question();
        question.setId(idGenerator.nextId("questions"));
        question.setEvaluationId(request.getEvaluationId());
        question.setText(request.getText());
        question.setOptions(request.getOptions());
        question.setCorrectAnswer(request.getCorrectAnswer());
        return toResponse(repository.save(question));
    }

    @Override
    public QuestionResponse update(Long id, QuestionRequest request) {
        Question question = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id " + id));
        question.setEvaluationId(request.getEvaluationId());
        question.setText(request.getText());
        question.setOptions(request.getOptions());
        question.setCorrectAnswer(request.getCorrectAnswer());
        return toResponse(repository.save(question));
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Question not found with id " + id);
        }
        repository.deleteById(id);
    }

    private QuestionResponse toResponse(Question question) {
        QuestionResponse response = new QuestionResponse();
        response.setId(question.getId());
        response.setEvaluationId(question.getEvaluationId());
        response.setText(question.getText());
        response.setOptions(question.getOptions());
        response.setCorrectAnswer(question.getCorrectAnswer());
        return response;
    }
}
