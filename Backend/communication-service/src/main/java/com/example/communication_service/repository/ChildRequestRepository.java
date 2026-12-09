package com.example.communication_service.repository;

import com.example.communication_service.model.ChildRequest;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChildRequestRepository extends MongoRepository<ChildRequest, String> {
    List<ChildRequest> findByChildIdOrderBySentAtDesc(String childId);
}
