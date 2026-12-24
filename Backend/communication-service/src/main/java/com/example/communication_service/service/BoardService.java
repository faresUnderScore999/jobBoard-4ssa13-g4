package com.example.communication_service.service;

import com.example.communication_service.dto.BoardRequest;
import com.example.communication_service.dto.BoardView;
import com.example.communication_service.exception.BusinessException;
import com.example.communication_service.exception.NotFoundException;
import com.example.communication_service.model.Board;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.repository.BoardRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BoardService {

    private final BoardRepository boards;
    private final PictogramService pictogramService;

    public BoardService(BoardRepository boards, PictogramService pictogramService) {
        this.boards = boards;
        this.pictogramService = pictogramService;
    }

    public Board get(String id) {
        return boards.findById(id).orElseThrow(() -> new NotFoundException("Tableau introuvable : " + id));
    }

    public BoardView view(String id) {
        return toView(get(id));
    }

    public List<BoardView> findByChild(String childId) {
        return boards.findByChildId(childId).stream().map(this::toView).toList();
    }

    public BoardView create(BoardRequest request) {
        Board board = new Board();
        board.setChildId(request.childId());
        board.setTitle(request.title().trim());
        board.setLevel(request.level() == 0 ? 1 : request.level());
        board.setPictogramIds(validateItems(board.getLevel(),
                request.pictogramIds() == null ? List.of() : request.pictogramIds()));
        return toView(boards.save(board));
    }

    public BoardView updateItems(String id, List<String> pictogramIds) {
        Board board = get(id);
        board.setPictogramIds(validateItems(board.getLevel(), pictogramIds));
        board.setUpdatedAt(LocalDateTime.now());
        return toView(boards.save(board));
    }

    public void delete(String id) {
        boards.delete(get(id));
    }

    public BoardView toView(Board board) {
        return BoardView.of(board, pictogramService.findAllInOrder(board.getPictogramIds()));
    }

    /**
     * Règles métier d'un tableau :
     * pas de doublon, taille max selon le niveau, et aucun pictogramme plus complexe que le niveau du tableau.
     */
    List<String> validateItems(int level, List<String> pictogramIds) {
        List<String> unique = new ArrayList<>(new LinkedHashSet<>(pictogramIds));
        if (unique.size() != pictogramIds.size()) {
            throw new BusinessException("Un pictogramme ne peut apparaître qu'une fois dans un tableau");
        }
        int max = Board.maxItemsForLevel(level);
        if (unique.size() > max) {
            throw new BusinessException("Un tableau de niveau " + level + " contient au maximum " + max + " pictogrammes");
        }
        for (Pictogram p : pictogramService.findAllInOrder(unique)) {
            if (p.getLevel() > level) {
                throw new BusinessException("Le pictogramme '" + p.getLabel() + "' (niveau " + p.getLevel()
                        + ") est trop complexe pour un tableau de niveau " + level);
            }
        }
        return unique;
    }
}
