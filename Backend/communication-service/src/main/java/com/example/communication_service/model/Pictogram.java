package com.example.communication_service.model;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("pictograms")
public class Pictogram {

    @Id
    private String id;
    private String label;
    private PictogramCategory category;
    private String imageUrl;
    /** Ressource d'origine (resource-service) si le pictogramme a été importé. */
    private String resourceId;
    /** Niveau de complexité 1 (simple) à 3 (avancé). */
    private int level = 1;
    private long usageCount;
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public PictogramCategory getCategory() { return category; }
    public void setCategory(PictogramCategory category) { this.category = category; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public long getUsageCount() { return usageCount; }
    public void setUsageCount(long usageCount) { this.usageCount = usageCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
