package com.example.communication_service.repository;

import com.example.communication_service.model.Board;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BoardRepository extends MongoRepository<Board, String> {
    List<Board> findByChildId(String childId);
    boolean existsByPictogramIdsContaining(String pictogramId);
}
