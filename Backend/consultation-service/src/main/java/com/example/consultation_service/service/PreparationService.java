package com.example.consultation_service.service;

import com.example.consultation_service.client.CoursClient;
import com.example.consultation_service.dto.CompetenceDto;
import com.example.consultation_service.dto.PreparationResponse;
import com.example.consultation_service.entity.Appointment;
import com.example.consultation_service.entity.AppointmentStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class PreparationService {

    private static final int WEAK_LIMIT = 50;    // en dessous : point faible
    private static final int STRONG_LIMIT = 75;  // à partir de : point fort

    private final AppointmentService appointmentService;
    private final CoursClient coursClient;

    public PreparationService(AppointmentService appointmentService, CoursClient coursClient) {
        this.appointmentService = appointmentService;
        this.coursClient = coursClient;
    }

    // S1 : fiche de préparation d'une consultation (appel synchrone vers cours-service)
    public PreparationResponse prepare(UUID appointmentId) {
        Appointment appointment = appointmentService.getById(appointmentId); // 404 si inexistant

        // Règle métier : pas de préparation pour un RDV annulé ou déjà terminé
        if (appointment.getStatus() == AppointmentStatus.ANNULE
                || appointment.getStatus() == AppointmentStatus.TERMINE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Pas de préparation pour un rendez-vous " + appointment.getStatus());
        }

        // Appel synchrone : on attend la réponse de cours-service
        List<CompetenceDto> competences = coursClient.getCompetencesByChild(toLong(appointment.getChildId()));

        int average = (int) competences.stream().mapToInt(CompetenceDto::mastery).average().orElse(0);
        List<String> weak = competences.stream()
                .filter(c -> c.mastery() < WEAK_LIMIT).map(CompetenceDto::name).toList();
        List<String> strong = competences.stream()
                .filter(c -> c.mastery() >= STRONG_LIMIT).map(CompetenceDto::name).toList();

        String advice;
        if (competences.isEmpty()) {
            advice = "Aucune compétence évaluée : prévoir une séance de bilan initial.";
        } else if (weak.isEmpty()) {
            advice = "Aucune difficulté majeure : consolider les acquis et fixer de nouveaux objectifs.";
        } else {
            advice = "Prévoir des exercices ciblés sur : " + String.join(", ", weak) + ".";
        }

        String specialist = appointment.getSpecialist().getFirstName() + " " + appointment.getSpecialist().getLastName();
        return new PreparationResponse(appointment.getId(), appointment.getChildId(), specialist,
                appointment.getStartAt(), average, weak, strong, advice);
    }

    // childId est un texte chez nous, un nombre dans cours-service
    private Long toLong(String childId) {
        try {
            return Long.valueOf(childId);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "childId doit être numérique pour interroger cours-service : " + childId);
        }
    }
}