package com.example.cours_service.repository;

import com.example.cours_service.domain.EvaluationResult;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface EvaluationResultRepository extends MongoRepository<EvaluationResult, Long> {
    List<EvaluationResult> findByEvaluationId(Long evaluationId);
    List<EvaluationResult> findByChildId(Long childId);
    EvaluationResult findByCompetenceId(Long competenceId);
}
