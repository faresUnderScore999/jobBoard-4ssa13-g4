package com.example.cours_service.repository;

import com.example.cours_service.domain.Competence;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface CompetenceRepository extends MongoRepository<Competence, Long> {
    List<Competence> findByChildId(Long childId);
}
