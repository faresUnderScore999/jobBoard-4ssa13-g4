package com.example.communication_service.repository;

import com.example.communication_service.model.BoardHistory;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BoardHistoryRepository extends MongoRepository<BoardHistory, String> {
    List<BoardHistory> findByBoardIdOrderByChangedAtDesc(String boardId);
}
