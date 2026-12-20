package tn.esprit.tic.ssa.resourceservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.tic.ssa.resourceservice.model.EvaluationRecommendation;

import java.util.List;

public interface EvaluationRecommendationRepository
        extends MongoRepository<EvaluationRecommendation, String> {

    List<EvaluationRecommendation>
    findByChildIdOrderByCreatedAtDesc(Long childId);
}