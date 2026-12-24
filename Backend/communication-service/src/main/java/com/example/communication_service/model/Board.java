package com.example.communication_service.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Tableau de communication d'un enfant : une grille ordonnée de pictogrammes. */
@Document("boards")
public class Board {

    /** Nombre maximal de cases de la grille selon le niveau (1 -> 8, 2 -> 16, 3 -> 32). */
    public static int maxItemsForLevel(int level) {
        return switch (level) {
            case 1 -> 8;
            case 2 -> 16;
            default -> 32;
        };
    }

    @Id
    private String id;
    @Indexed
    private String childId;
    private String title;
    private int level = 1;
    private List<String> pictogramIds = new ArrayList<>();
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getChildId() { return childId; }
    public void setChildId(String childId) { this.childId = childId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public List<String> getPictogramIds() { return pictogramIds; }
    public void setPictogramIds(List<String> pictogramIds) { this.pictogramIds = pictogramIds; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
