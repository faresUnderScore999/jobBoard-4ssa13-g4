package com.example.consultation_service.service;

import com.example.consultation_service.client.CoursClient;
import com.example.consultation_service.client.GameClient;
import com.example.consultation_service.dto.CompetenceDto;
import com.example.consultation_service.dto.DossierResponse;
import com.example.consultation_service.dto.SessionDto;
import com.example.consultation_service.entity.Appointment;
import com.example.consultation_service.entity.AppointmentStatus;
import com.example.consultation_service.repository.AppointmentRepository;
import com.example.consultation_service.repository.FollowUpNoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class DossierService {

    private final AppointmentRepository appointmentRepository;
    private final FollowUpNoteRepository noteRepository;
    private final CoursClient coursClient;
    private final GameClient gameClient;

    public DossierService(AppointmentRepository appointmentRepository,
                          FollowUpNoteRepository noteRepository,
                          CoursClient coursClient,
                          GameClient gameClient) {
        this.appointmentRepository = appointmentRepository;
        this.noteRepository = noteRepository;
        this.coursClient = coursClient;
        this.gameClient = gameClient;
    }

    // S3 : dossier de suivi complet (appels synchrones vers cours-service ET game-service)
    public DossierResponse dossier(String childId) {
        // 1. données de consultation-service
        List<Appointment> appointments = appointmentRepository.findByChildId(childId);
        int completed = (int) appointments.stream().filter(a -> a.getStatus() == AppointmentStatus.TERMINE).count();
        int cancelled = (int) appointments.stream().filter(a -> a.getStatus() == AppointmentStatus.ANNULE).count();
        int attendanceRate = (completed + cancelled) == 0 ? 100 : completed * 100 / (completed + cancelled);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.EN_ATTENTE || a.getStatus() == AppointmentStatus.CONFIRME)
                .map(Appointment::getStartAt)
                .filter(d -> d != null && d.isAfter(now))
                .min(Comparator.naturalOrder())
                .orElse(null);

        int notes = appointments.stream()
                .mapToInt(a -> noteRepository.findByAppointmentId(a.getId()).size())
                .sum();

        // 2. appel synchrone à cours-service : compétences
        List<CompetenceDto> competences = coursClient.getCompetencesByChild(toLong(childId));
        int averageMastery = (int) competences.stream().mapToInt(CompetenceDto::mastery).average().orElse(0);

        // 3. appel synchrone à game-service : parties de l'enfant
        List<SessionDto> sessions = gameClient.getSessions().stream()
                .filter(s -> childId.equals(s.childId()))
                .toList();
        int averageGameScore = (int) sessions.stream().mapToInt(SessionDto::score).average().orElse(0);

        // 4. synthèse : statut global à partir des deux services
        String status;
        if (competences.isEmpty() && sessions.isEmpty()) {
            status = "DONNEES_INSUFFISANTES";
        } else if (averageMastery < 50 || averageGameScore < 50) {
            status = "SUIVI_RENFORCE";
        } else if (averageMastery >= 70 && averageGameScore >= 70) {
            status = "BONNE_EVOLUTION";
        } else {
            status = "A_SURVEILLER";
        }

        return new DossierResponse(childId, appointments.size(), completed, cancelled, attendanceRate,
                next, notes, competences, averageMastery, sessions.size(), averageGameScore, status);
    }

    private Long toLong(String childId) {
        try {
            return Long.valueOf(childId);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "childId doit être numérique pour interroger cours-service : " + childId);
        }
    }
}