package tn.esprit.tic.ssa.resourceservice.event;

import java.time.LocalDateTime;

public record ResourceCreatedEvent(
        String resourceId,
        String title,
        String type,
        String level,
        Integer minAge,
        Integer maxAge,
        LocalDateTime createdAt
) {
}
