package com.example.communication_service.integration;

import com.example.communication_service.client.CoursClient;
import com.example.communication_service.client.RemoteDtos.CompetenceDto;
import com.example.communication_service.exception.BusinessException;
import com.example.communication_service.messaging.CommunicationEventPublisher;
import com.example.communication_service.messaging.CommunicationEvents.BoardAdaptedEvent;
import com.example.communication_service.model.Board;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.repository.BoardRepository;
import com.example.communication_service.service.BoardService;
import com.example.communication_service.service.PictogramService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Synchrone (1 service) : adapter la complexité du tableau à la maîtrise réelle de l'enfant,
 * calculée à partir de ses compétences évaluées dans le cours-service.
 */
@Service
public class BoardAdaptationService {

    public record AdaptationResult(String boardId, String childId, int averageMastery, String weakestCompetence,
                                   int previousLevel, int newLevel, List<String> removedPictogramIds) {
    }

    private final CoursClient coursClient;
    private final BoardService boardService;
    private final BoardRepository boards;
    private final PictogramService pictogramService;
    private final CommunicationEventPublisher events;

    public BoardAdaptationService(CoursClient coursClient, BoardService boardService, BoardRepository boards,
                                  PictogramService pictogramService, CommunicationEventPublisher events) {
        this.coursClient = coursClient;
        this.boardService = boardService;
        this.boards = boards;
        this.pictogramService = pictogramService;
        this.events = events;
    }

    public AdaptationResult adaptToMastery(String boardId) {
        Board board = boardService.get(boardId);
        Long coursChildId = parseChildId(board.getChildId());

        List<CompetenceDto> competences = RemoteCall.call("cours-service",
                "Aucune compétence pour l'enfant " + board.getChildId(),
                () -> coursClient.competencesOfChild(coursChildId));
        if (competences == null || competences.isEmpty()) {
            throw new BusinessException("Aucune compétence évaluée pour l'enfant " + board.getChildId()
                    + " : impossible d'adapter le tableau");
        }

        int average = averageMastery(competences);
        int previousLevel = board.getLevel();
        int newLevel = levelForMastery(average);

        List<Pictogram> current = pictogramService.findAllInOrder(board.getPictogramIds());
        List<String> kept = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        int max = Board.maxItemsForLevel(newLevel);
        for (Pictogram p : current) {
            if (p.getLevel() <= newLevel && kept.size() < max) {
                kept.add(p.getId());
            } else {
                removed.add(p.getId());
            }
        }

        board.setLevel(newLevel);
        board.setPictogramIds(kept);
        board.setUpdatedAt(LocalDateTime.now());
        boards.save(board);

        String weakest = competences.stream().min(Comparator.comparingInt(CompetenceDto::mastery))
                .map(CompetenceDto::name).orElse(null);
        if (newLevel != previousLevel || !removed.isEmpty()) {
            // Asynchrone (RabbitMQ) : historique + notification des adultes
            events.boardAdapted(new BoardAdaptedEvent(board.getId(), board.getChildId(), previousLevel, newLevel,
                    average, removed.size(), weakest));
        }
        return new AdaptationResult(board.getId(), board.getChildId(), average, weakest, previousLevel, newLevel, removed);
    }

    static int averageMastery(List<CompetenceDto> competences) {
        return (int) Math.round(competences.stream().mapToInt(CompetenceDto::mastery).average().orElse(0));
    }

    /** Maîtrise moyenne < 40 % -> niveau 1 ; < 70 % -> niveau 2 ; sinon niveau 3. */
    static int levelForMastery(int averageMastery) {
        if (averageMastery < 40) {
            return 1;
        }
        return averageMastery < 70 ? 2 : 3;
    }

    private static Long parseChildId(String childId) {
        try {
            return Long.valueOf(childId);
        } catch (NumberFormatException e) {
            throw new BusinessException("Le cours-service attend un identifiant d'enfant numérique (reçu : " + childId + ")");
        }
    }
}
