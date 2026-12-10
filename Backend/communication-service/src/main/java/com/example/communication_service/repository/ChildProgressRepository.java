package com.example.communication_service.repository;

import com.example.communication_service.model.ChildProgress;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChildProgressRepository extends MongoRepository<ChildProgress, String> {
}
