
package tn.esprit.tic.ssa.resourceservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.model.ResourceConsultation;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceConsultationRepository;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceRepository;
import tn.esprit.tic.ssa.resourceservice.event.ResourceConsultedEvent;
import tn.esprit.tic.ssa.resourceservice.publisher.ResourceEventPublisher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ResourceConsultationService {

    private final ResourceConsultationRepository consultationRepository;
    private final ResourceRepository resourceRepository;
    private final ResourceEventPublisher resourceEventPublisher;

    public ResourceConsultation create(
            ResourceConsultation consultation) {

        if (consultation.getResourceId() == null
                || consultation.getResourceId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "resourceId obligatoire");
        }

        if (!resourceRepository.existsById(
                consultation.getResourceId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ressource introuvable");
        }

        if (consultation.getChildId() == null
                || consultation.getChildId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "childId obligatoire");
        }

        if (consultation.getDuration() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La duree doit etre positive");
        }

        consultation.setId(null);
        consultation.setDateConsultation(LocalDateTime.now());

        ResourceConsultation saved =
                consultationRepository.save(consultation);

        ResourceConsultedEvent event =
                new ResourceConsultedEvent(
                        UUID.randomUUID().toString(),
                        saved.getId(),
                        saved.getResourceId(),
                        saved.getChildId(),
                        saved.getDuration(),
                        saved.getDateConsultation()
                );

        resourceEventPublisher.publishConsultation(event);

        return saved;
    }

    public List<ResourceConsultation> findAll() {
        return consultationRepository.findAll();
    }

    public List<ResourceConsultation> findByChildId(
            String childId) {
        return consultationRepository.findByChildId(childId);
    }
}
