package tn.esprit.tic.ssa.resourceservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.tic.ssa.resourceservice.model.ResourceConsultation;

import java.util.List;

public interface ResourceConsultationRepository
        extends MongoRepository<ResourceConsultation, String> {

    List<ResourceConsultation> findByChildId(String childId);
}