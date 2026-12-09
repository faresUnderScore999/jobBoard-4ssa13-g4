package com.example.communication_service.repository;

import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PictogramRepository extends MongoRepository<Pictogram, String> {
    List<Pictogram> findByCategory(PictogramCategory category);
    boolean existsByResourceId(String resourceId);
}
