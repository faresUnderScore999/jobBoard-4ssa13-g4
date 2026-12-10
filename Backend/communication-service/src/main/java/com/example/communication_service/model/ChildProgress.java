package com.example.communication_service.model;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Suivi des parties réussies d'affilée d'un enfant (alimenté par les événements game.played). */
@Document("child_progress")
public class ChildProgress {

    @Id
    private String childId;
    private int consecutiveHighScores;
    private int lastScore;
    private LocalDateTime updatedAt = LocalDateTime.now();

    public ChildProgress() {
    }

    public ChildProgress(String childId) {
        this.childId = childId;
    }

    public String getChildId() { return childId; }
    public void setChildId(String childId) { this.childId = childId; }
    public int getConsecutiveHighScores() { return consecutiveHighScores; }
    public void setConsecutiveHighScores(int consecutiveHighScores) { this.consecutiveHighScores = consecutiveHighScores; }
    public int getLastScore() { return lastScore; }
    public void setLastScore(int lastScore) { this.lastScore = lastScore; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
