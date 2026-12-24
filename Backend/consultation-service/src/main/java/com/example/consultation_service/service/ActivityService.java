package com.example.consultation_service.service;

import com.example.consultation_service.client.GameClient;
import com.example.consultation_service.dto.ActivityReportResponse;
import com.example.consultation_service.dto.SessionDto;
import com.example.consultation_service.entity.Appointment;
import com.example.consultation_service.entity.AppointmentStatus;
import com.example.consultation_service.repository.AppointmentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class ActivityService {

    private final AppointmentRepository appointmentRepository;
    private final GameClient gameClient;

    public ActivityService(AppointmentRepository appointmentRepository, GameClient gameClient) {
        this.appointmentRepository = appointmentRepository;
        this.gameClient = gameClient;
    }

    // S2 : bilan des jeux de l'enfant depuis sa dernière consultation terminée (appel vers game-service)
    public ActivityReportResponse report(String childId) {
        // 1. date de la dernière consultation terminée (sinon : tout l'historique)
        LocalDateTime since = appointmentRepository
                .findFirstByChildIdAndStatusOrderByEndAtDesc(childId, AppointmentStatus.TERMINE)
                .map(Appointment::getEndAt)
                .orElse(null);

        // 2. appel synchrone à game-service, puis filtre sur l'enfant et la période
        List<SessionDto> sessions = gameClient.getSessions().stream()
                .filter(s -> childId.equals(s.childId()))
                .filter(s -> since == null || (s.playedAt() != null && s.playedAt().isAfter(since)))
                .sorted(Comparator.comparing(SessionDto::playedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();

        if (sessions.isEmpty()) {
            return new ActivityReportResponse(childId, since, 0, 0, 0, "AUCUNE_DONNEE",
                    "Aucune partie jouée sur la période : encourager l'enfant à utiliser les jeux.");
        }

        // 3. indicateurs
        int average = (int) sessions.stream().mapToInt(SessionDto::score).average().orElse(0);
        int distinctGames = (int) sessions.stream().map(SessionDto::gameId).distinct().count();

        // 4. tendance : 1re moitié des parties comparée à la 2e moitié
        int middle = sessions.size() / 2;
        String trend = "STABLE";
        if (middle > 0) {
            double first = sessions.subList(0, middle).stream().mapToInt(SessionDto::score).average().orElse(0);
            double second = sessions.subList(middle, sessions.size()).stream().mapToInt(SessionDto::score).average().orElse(0);
            if (second > first + 5) trend = "EN_PROGRESSION";
            else if (second < first - 5) trend = "EN_BAISSE";
        }

        String comment = switch (trend) {
            case "EN_PROGRESSION" -> "Les scores progressent : continuer le programme actuel.";
            case "EN_BAISSE" -> "Les scores baissent : en parler pendant la consultation.";
            default -> "Les scores sont stables.";
        };

        return new ActivityReportResponse(childId, since, sessions.size(), distinctGames, average, trend, comment);
    }
}