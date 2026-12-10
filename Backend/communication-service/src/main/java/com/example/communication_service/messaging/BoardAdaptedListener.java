package com.example.communication_service.messaging;

import com.example.communication_service.messaging.CommunicationEvents.BoardAdaptedEvent;
import com.example.communication_service.model.BoardHistory;
import com.example.communication_service.model.Notification;
import com.example.communication_service.model.NotificationType;
import com.example.communication_service.repository.BoardHistoryRepository;
import com.example.communication_service.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Asynchrone 3 : quand le tableau est adapté au niveau de l'enfant, on historise le changement
 * (suivi de progression) et on prévient les adultes avec un message adapté (progrès ou simplification).
 */
@Component
public class BoardAdaptedListener {

    private static final Logger log = LoggerFactory.getLogger(BoardAdaptedListener.class);

    private final BoardHistoryRepository history;
    private final NotificationRepository notifications;

    public BoardAdaptedListener(BoardHistoryRepository history, NotificationRepository notifications) {
        this.history = history;
        this.notifications = notifications;
    }

    @RabbitListener(queues = MessagingConfig.Q_BOARD_NOTIFICATIONS, containerFactory = MessagingConfig.JSON_LISTENER_FACTORY)
    public void onBoardAdapted(BoardAdaptedEvent event) {
        BoardHistory h = new BoardHistory();
        h.setBoardId(event.boardId());
        h.setChildId(event.childId());
        h.setPreviousLevel(event.previousLevel());
        h.setNewLevel(event.newLevel());
        h.setAverageMastery(event.averageMastery());
        h.setRemovedPictograms(event.removedPictograms());
        history.save(h);

        notifications.save(Notification.of(event.childId(), NotificationType.TABLEAU_ADAPTE, message(event),
                event.boardId()));
        log.info("[RabbitMQ] tableau {} : niveau {} -> {}", event.boardId(), event.previousLevel(), event.newLevel());
    }

    static String message(BoardAdaptedEvent e) {
        if (e.newLevel() > e.previousLevel()) {
            return "Bravo ! Maîtrise moyenne de " + e.averageMastery() + " % : le tableau passe au niveau " + e.newLevel()
                    + ". Vous pouvez y ajouter de nouveaux pictogrammes.";
        }
        if (e.newLevel() < e.previousLevel()) {
            return "Le tableau a été simplifié au niveau " + e.newLevel() + " (" + e.removedPictograms()
                    + " pictogramme(s) retiré(s))"
                    + (e.weakestCompetence() != null ? ". Compétence à travailler : " + e.weakestCompetence() : "") + ".";
        }
        return "Le tableau reste au niveau " + e.newLevel() + " : " + e.removedPictograms()
                + " pictogramme(s) trop complexe(s) retiré(s).";
    }
}
