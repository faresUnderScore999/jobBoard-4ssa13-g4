package com.example.communication_service.model;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Trace de chaque changement de niveau d'un tableau (suivi de la progression de l'enfant). */
@Document("board_history")
public class BoardHistory {

    @Id
    private String id;
    @Indexed
    private String boardId;
    private String childId;
    private int previousLevel;
    private int newLevel;
    private int averageMastery;
    private int removedPictograms;
    private LocalDateTime changedAt = LocalDateTime.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getBoardId() { return boardId; }
    public void setBoardId(String boardId) { this.boardId = boardId; }
    public String getChildId() { return childId; }
    public void setChildId(String childId) { this.childId = childId; }
    public int getPreviousLevel() { return previousLevel; }
    public void setPreviousLevel(int previousLevel) { this.previousLevel = previousLevel; }
    public int getNewLevel() { return newLevel; }
    public void setNewLevel(int newLevel) { this.newLevel = newLevel; }
    public int getAverageMastery() { return averageMastery; }
    public void setAverageMastery(int averageMastery) { this.averageMastery = averageMastery; }
    public int getRemovedPictograms() { return removedPictograms; }
    public void setRemovedPictograms(int removedPictograms) { this.removedPictograms = removedPictograms; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
