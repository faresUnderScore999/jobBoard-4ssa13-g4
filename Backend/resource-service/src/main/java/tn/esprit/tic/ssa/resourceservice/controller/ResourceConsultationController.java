package tn.esprit.tic.ssa.resourceservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.dto.UserProfileDto;
import tn.esprit.tic.ssa.resourceservice.model.ResourceConsultation;
import tn.esprit.tic.ssa.resourceservice.service.KeycloakUserService;
import tn.esprit.tic.ssa.resourceservice.service.ResourceConsultationService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resources/consultations")
public class ResourceConsultationController {

    private final ResourceConsultationService consultationService;
    private final KeycloakUserService keycloakUserService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceConsultation create(
            @RequestBody ResourceConsultation consultation) {

        UserProfileDto user =
                keycloakUserService.getCurrentUser();

        if (user == null
                || !user.isActive()
                || !"CHILD".equalsIgnoreCase(user.getRole())
                || user.getKeycloakUserId() == null
                || user.getKeycloakUserId().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acces reserve aux enfants");
        }

        consultation.setChildId(user.getKeycloakUserId());

        return consultationService.create(consultation);
    }
}