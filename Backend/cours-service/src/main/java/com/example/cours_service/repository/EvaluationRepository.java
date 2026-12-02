package com.example.cours_service.repository;

import com.example.cours_service.domain.Evaluation;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface EvaluationRepository extends MongoRepository<Evaluation, Long> {
    List<Evaluation> findByCourseId(Long courseId);
}
