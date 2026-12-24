package tn.esprit.tic.ssa.resourceservice.event;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceConsultedEvent implements Serializable {

    private String eventId;
    private String consultationId;
    private String resourceId;
    private String childId;
    private int duration;
    private LocalDateTime dateConsultation;
}