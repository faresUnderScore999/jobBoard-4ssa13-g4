package com.example.cours_service.repository;

import com.example.cours_service.domain.Question;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface QuestionRepository extends MongoRepository<Question, Long> {
    List<Question> findByEvaluationId(Long evaluationId);
}
