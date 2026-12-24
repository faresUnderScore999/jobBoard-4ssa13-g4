
package tn.esprit.tic.ssa.resourceservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.model.ProcessedConsultation;
import tn.esprit.tic.ssa.resourceservice.model.ResourceStatistics;
import tn.esprit.tic.ssa.resourceservice.repository.ProcessedConsultationRepository;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ResourceStatisticsService {

    private final ProcessedConsultationRepository consultationRepository;
    private final ResourceRepository resourceRepository;

    public ResourceStatistics getStatistics(String resourceId) {

        if (!resourceRepository.existsById(resourceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ressource introuvable");
        }

        List<ProcessedConsultation> consultations =
                consultationRepository.findByResourceId(resourceId);

        long totalConsultations = consultations.size();

        long totalDuration = consultations.stream()
                .mapToLong(ProcessedConsultation::getDuration)
                .sum();

        double averageDuration = totalConsultations == 0
                ? 0
                : (double) totalDuration / totalConsultations;

        LocalDateTime lastConsultation = consultations.stream()
                .map(ProcessedConsultation::getDateConsultation)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        return new ResourceStatistics(
                resourceId,
                resourceId,
                totalConsultations,
                totalDuration,
                averageDuration,
                lastConsultation
        );
    }
}
