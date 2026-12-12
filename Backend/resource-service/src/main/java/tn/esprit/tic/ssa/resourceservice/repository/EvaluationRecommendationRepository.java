package tn.esprit.tic.ssa.resourceservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.tic.ssa.resourceservice.model.EvaluationRecommendation;

public interface EvaluationRecommendationRepository
        extends MongoRepository<EvaluationRecommendation, String> {
}