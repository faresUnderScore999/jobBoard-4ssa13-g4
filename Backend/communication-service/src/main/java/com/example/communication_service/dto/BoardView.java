package com.example.communication_service.dto;

import com.example.communication_service.model.Board;
import com.example.communication_service.model.Pictogram;
import java.time.LocalDateTime;
import java.util.List;

/** Tableau avec ses pictogrammes résolus, prêt à être affiché par le front. */
public record BoardView(
        String id,
        String childId,
        String title,
        int level,
        int maxItems,
        List<Pictogram> pictograms,
        LocalDateTime updatedAt) {

    public static BoardView of(Board board, List<Pictogram> pictograms) {
        return new BoardView(board.getId(), board.getChildId(), board.getTitle(), board.getLevel(),
                Board.maxItemsForLevel(board.getLevel()), pictograms, board.getUpdatedAt());
    }
}
