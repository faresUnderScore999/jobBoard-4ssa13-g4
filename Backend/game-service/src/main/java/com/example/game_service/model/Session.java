package com.example.game_service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "sessions")
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "child_id")
    private String childId;
    private int score;

    @Column(name = "played_at")
    private LocalDateTime playedAt;

    @Column(name = "game_id")
    private Long gameId;

    @Column(name = "reward_id")
    private Long rewardId;

    public Session() {
    }

    public Session(Long id, String childId, int score, LocalDateTime playedAt, Long gameId, Long rewardId) {
        this.id = id;
        this.childId = childId;
        this.score = score;
        this.playedAt = playedAt;
        this.gameId = gameId;
        this.rewardId = rewardId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getChildId() {
        return childId;
    }

    public void setChildId(String childId) {
        this.childId = childId;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public LocalDateTime getPlayedAt() {
        return playedAt;
    }

    public void setPlayedAt(LocalDateTime playedAt) {
        this.playedAt = playedAt;
    }

    public Long getGameId() {
        return gameId;
    }

    public void setGameId(Long gameId) {
        this.gameId = gameId;
    }

    public Long getRewardId() {
        return rewardId;
    }

    public void setRewardId(Long rewardId) {
        this.rewardId = rewardId;
    }

    @Override
    public String toString() {
        return "Session{" +
                "id=" + id +
                ", childId='" + childId + '\'' +
                ", score=" + score +
                ", playedAt=" + playedAt +
                ", gameId=" + gameId +
                ", rewardId=" + rewardId +
                '}';
    }
}
