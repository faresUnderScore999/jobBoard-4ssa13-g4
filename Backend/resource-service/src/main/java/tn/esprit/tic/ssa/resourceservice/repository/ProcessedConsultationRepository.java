package tn.esprit.tic.ssa.resourceservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.tic.ssa.resourceservice.model.ProcessedConsultation;

import java.util.List;

public interface ProcessedConsultationRepository
        extends MongoRepository<ProcessedConsultation, String> {

    List<ProcessedConsultation> findByResourceId(
            String resourceId);
}