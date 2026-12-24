package com.example.communication_service.model;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Notification destinée aux adultes (parent, éducateur, spécialiste) qui suivent l'enfant. */
@Document("notifications")
public class Notification {

    @Id
    private String id;
    @Indexed
    private String childId;
    private NotificationType type;
    private String message;
    /** Identifiant de la demande ou du tableau concerné. */
    private String referenceId;
    private boolean read;
    private LocalDateTime createdAt = LocalDateTime.now();

    public static Notification of(String childId, NotificationType type, String message, String referenceId) {
        Notification n = new Notification();
        n.setChildId(childId);
        n.setType(type);
        n.setMessage(message);
        n.setReferenceId(referenceId);
        return n;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getChildId() { return childId; }
    public void setChildId(String childId) { this.childId = childId; }
    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
