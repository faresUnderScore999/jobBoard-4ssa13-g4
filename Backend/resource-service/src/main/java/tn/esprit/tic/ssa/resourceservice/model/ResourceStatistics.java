package tn.esprit.tic.ssa.resourceservice.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "resource_statistics")
public class ResourceStatistics {

    @Id
    private String id;

    private String resourceId;

    private long totalConsultations;

    private long totalDuration;

    private double averageDuration;

    private LocalDateTime lastConsultation;
}