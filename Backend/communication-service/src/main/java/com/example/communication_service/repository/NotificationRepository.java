package com.example.communication_service.repository;

import com.example.communication_service.model.Notification;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    List<Notification> findByChildIdOrderByCreatedAtDesc(String childId);
    List<Notification> findByChildIdAndReadFalseOrderByCreatedAtDesc(String childId);
}
