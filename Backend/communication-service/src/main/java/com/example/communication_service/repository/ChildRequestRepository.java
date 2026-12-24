package com.example.communication_service.repository;

import com.example.communication_service.model.ChildRequest;
import com.example.communication_service.model.RequestPriority;
import com.example.communication_service.model.RequestStatus;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChildRequestRepository extends MongoRepository<ChildRequest, String> {
    List<ChildRequest> findByChildIdOrderBySentAtDesc(String childId);

    long countByChildIdAndPriorityAndStatusNotAndSentAtAfter(String childId, RequestPriority priority,
                                                             RequestStatus status, LocalDateTime after);
}
