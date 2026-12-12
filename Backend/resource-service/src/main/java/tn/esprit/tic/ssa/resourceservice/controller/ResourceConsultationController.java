
package tn.esprit.tic.ssa.resourceservice.controller;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.client.AuthUserClient;
import tn.esprit.tic.ssa.resourceservice.dto.UserProfileDto;
import tn.esprit.tic.ssa.resourceservice.model.ResourceConsultation;
import tn.esprit.tic.ssa.resourceservice.service.ResourceConsultationService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resources/consultations")
public class ResourceConsultationController {

    private final ResourceConsultationService consultationService;
    private final AuthUserClient authUserClient;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceConsultation create(
            @RequestBody ResourceConsultation consultation,
            @RequestHeader(value = "Authorization",
                    required = false) String authorization) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED);
        }

        UserProfileDto user;

        try {
            user = authUserClient.getCurrentUser(authorization);
        } catch (FeignException e) {
            if (e.status() == 401) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED);
            }
            if (e.status() == 403) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN);
            }
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE);
        }

        if (user == null || !user.isActive()
                || !"CHILD".equalsIgnoreCase(user.getRole())
                || user.getKeycloakUserId() == null
                || user.getKeycloakUserId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }

        consultation.setChildId(user.getKeycloakUserId());

        return consultationService.create(consultation);
    }
}
