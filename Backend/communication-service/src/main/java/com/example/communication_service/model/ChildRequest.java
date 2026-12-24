package com.example.communication_service.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Demande envoyée par l'enfant en combinant des pictogrammes de son tableau. */
@Document("child_requests")
public class ChildRequest {

    @Id
    private String id;
    private String boardId;
    @Indexed
    private String childId;
    private List<String> pictogramIds = new ArrayList<>();
    /** Phrase reconstruite à partir des libellés des pictogrammes (ex. "Je veux boire"). */
    private String sentence;
    private RequestPriority priority = RequestPriority.NORMAL;
    private RequestStatus status = RequestStatus.SENT;
    private LocalDateTime sentAt = LocalDateTime.now();
    private LocalDateTime acknowledgedAt;
    private LocalDateTime resolvedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getBoardId() { return boardId; }
    public void setBoardId(String boardId) { this.boardId = boardId; }
    public String getChildId() { return childId; }
    public void setChildId(String childId) { this.childId = childId; }
    public List<String> getPictogramIds() { return pictogramIds; }
    public void setPictogramIds(List<String> pictogramIds) { this.pictogramIds = pictogramIds; }
    public String getSentence() { return sentence; }
    public void setSentence(String sentence) { this.sentence = sentence; }
    public RequestPriority getPriority() { return priority; }
    public void setPriority(RequestPriority priority) { this.priority = priority; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
}
