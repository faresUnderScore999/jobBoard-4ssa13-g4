package com.example.communication_service.controller;

import com.example.communication_service.exception.NotFoundException;
import com.example.communication_service.model.BoardHistory;
import com.example.communication_service.model.Notification;
import com.example.communication_service.repository.BoardHistoryRepository;
import com.example.communication_service.repository.NotificationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Résultats des traitements asynchrones (RabbitMQ) : notifications et historique des tableaux. */
@RestController
@RequestMapping("/communications")
@Tag(name = "Communication asynchrone", description = "Notifications et historique produits par les consommateurs RabbitMQ")
public class NotificationController {

    private final NotificationRepository notifications;
    private final BoardHistoryRepository history;

    public NotificationController(NotificationRepository notifications, BoardHistoryRepository history) {
        this.notifications = notifications;
        this.history = history;
    }

    @GetMapping("/notifications/child/{childId}")
    @Operation(summary = "Notifications d'un enfant (alertes urgentes, escalades, tableau adapté)")
    public List<Notification> byChild(@PathVariable String childId,
                                      @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return unreadOnly
                ? notifications.findByChildIdAndReadFalseOrderByCreatedAtDesc(childId)
                : notifications.findByChildIdOrderByCreatedAtDesc(childId);
    }

    @PatchMapping("/notifications/{id}/read")
    @Operation(summary = "Marquer une notification comme lue")
    public Notification markRead(@PathVariable String id) {
        Notification n = notifications.findById(id)
                .orElseThrow(() -> new NotFoundException("Notification introuvable : " + id));
        n.setRead(true);
        return notifications.save(n);
    }

    @GetMapping("/boards/{id}/history")
    @Operation(summary = "Historique des changements de niveau d'un tableau")
    public List<BoardHistory> boardHistory(@PathVariable String id) {
        return history.findByBoardIdOrderByChangedAtDesc(id);
    }
}
