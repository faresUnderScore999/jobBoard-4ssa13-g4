package tn.esprit.tic.ssa.resourceservice.model;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "processed_consultations")
public class ProcessedConsultation {

    @Id
    private String consultationId;

    private String resourceId;

    private int duration;

    private LocalDateTime dateConsultation;
}