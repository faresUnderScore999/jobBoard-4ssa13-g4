package com.example.communication_service.messaging;

import java.time.LocalDateTime;
import java.util.List;

/** Messages JSON publiés par communication-service. */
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

    /**
     * Routing key resource.consulted, sur l'exchange de resource-service : l'enfant a utilisé un pictogramme
     * qui vient d'une ressource. Les noms des champs sont ceux attendus par resource-service.
     */
    public record ResourceUsedEvent(String eventId, String consultationId, String resourceId, String childId,
                                    int duration, LocalDateTime dateConsultation) {
    }
}
