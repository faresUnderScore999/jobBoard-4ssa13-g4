package com.example.communication_service.messaging;

import java.time.LocalDateTime;
import java.util.List;

/** Messages JSON publiés sur l'exchange "communication.exchange". */
public final class CommunicationEvents {

    private CommunicationEvents() {
    }

    /** Routing key communication.request.urgent */
    public record RequestUrgentEvent(String requestId, String childId, String boardId, String sentence,
                                     LocalDateTime sentAt) {
    }

    /** Routing key communication.request.sent */
    public record RequestSentEvent(String requestId, String childId, String boardId, List<String> pictogramIds) {
    }

    /** Routing key communication.board.adapted */
    public record BoardAdaptedEvent(String boardId, String childId, int previousLevel, int newLevel,
                                    int averageMastery, int removedPictograms, String weakestCompetence) {
    }
}
