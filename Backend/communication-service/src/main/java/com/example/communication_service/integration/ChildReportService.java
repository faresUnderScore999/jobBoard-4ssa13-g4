package com.example.communication_service.integration;

import com.example.communication_service.client.ConsultationClient;
import com.example.communication_service.client.GameClient;
import com.example.communication_service.client.RemoteDtos.AppointmentDto;
import com.example.communication_service.client.RemoteDtos.GameSessionDto;
import com.example.communication_service.model.ChildRequest;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.RequestPriority;
import com.example.communication_service.model.RequestStatus;
import com.example.communication_service.repository.ChildRequestRepository;
import com.example.communication_service.repository.PictogramRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Synchrone (2 services : consultation-service + game-service) : bilan de communication d'un enfant
 * pour le spécialiste, croisé avec ses rendez-vous et ses résultats de jeux, avec des alertes métier.
 * Si un service est indisponible, le bilan est quand même produit et la source est signalée.
 */
@Service
public class ChildReportService {

    private static final Logger log = LoggerFactory.getLogger(ChildReportService.class);

    public record PictogramUsage(String pictogramId, String label, long uses) {
    }

    public record CommunicationStats(int totalRequests, int urgentRequests, int pendingRequests,
                                     Long averageAcknowledgeMinutes, List<PictogramUsage> mostUsedPictograms) {
    }

    public record ConsultationStats(int totalAppointments, AppointmentDto nextAppointment, AppointmentDto lastAppointment) {
    }

    public record GameStats(int sessionsLast30Days, Double averageScore, String trend) {
    }

    public record ChildReport(String childId, LocalDateTime generatedAt, CommunicationStats communication,
                              ConsultationStats consultations, GameStats games, List<String> alerts,
                              List<String> unavailableSources) {
    }

    private final ChildRequestRepository requests;
    private final PictogramRepository pictograms;
    private final ConsultationClient consultationClient;
    private final GameClient gameClient;

    public ChildReportService(ChildRequestRepository requests, PictogramRepository pictograms,
                              ConsultationClient consultationClient, GameClient gameClient) {
        this.requests = requests;
        this.pictograms = pictograms;
        this.consultationClient = consultationClient;
        this.gameClient = gameClient;
    }

    public ChildReport report(String childId) {
        LocalDateTime now = LocalDateTime.now();
        List<String> unavailable = new ArrayList<>();

        List<ChildRequest> history = requests.findByChildIdOrderBySentAtDesc(childId);
        CommunicationStats communication = communicationStats(history);

        List<AppointmentDto> appointments = null;
        try {
            appointments = consultationClient.appointmentsOfChild(childId);
        } catch (RuntimeException e) {
            log.warn("consultation-service indisponible pour le bilan de {} : {}", childId, e.getMessage());
            unavailable.add("consultation-service");
        }
        List<GameSessionDto> sessions = null;
        try {
            sessions = gameClient.allSessions().stream().filter(s -> childId.equals(s.childId())).toList();
        } catch (RuntimeException e) {
            log.warn("game-service indisponible pour le bilan de {} : {}", childId, e.getMessage());
            unavailable.add("game-service");
        }

        ConsultationStats consultations = appointments == null ? null : consultationStats(appointments, now);
        GameStats games = sessions == null ? null : gameStats(sessions, now);
        List<String> alerts = alerts(history, consultations, games, now);
        return new ChildReport(childId, now, communication, consultations, games, alerts, unavailable);
    }

    CommunicationStats communicationStats(List<ChildRequest> history) {
        int urgent = (int) history.stream().filter(r -> r.getPriority() == RequestPriority.URGENT).count();
        int pending = (int) history.stream().filter(r -> r.getStatus() != RequestStatus.RESOLVED).count();
        List<Long> ackMinutes = history.stream()
                .filter(r -> r.getAcknowledgedAt() != null)
                .map(r -> Duration.between(r.getSentAt(), r.getAcknowledgedAt()).toMinutes())
                .toList();
        Long avgAck = ackMinutes.isEmpty() ? null
                : Math.round(ackMinutes.stream().mapToLong(Long::longValue).average().orElse(0));

        Map<String, Long> counts = history.stream().flatMap(r -> r.getPictogramIds().stream())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        Map<String, Pictogram> byId = pictograms.findAllById(counts.keySet()).stream()
                .collect(Collectors.toMap(Pictogram::getId, Function.identity()));
        List<PictogramUsage> top = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> new PictogramUsage(e.getKey(),
                        byId.containsKey(e.getKey()) ? byId.get(e.getKey()).getLabel() : "(supprimé)", e.getValue()))
                .toList();
        return new CommunicationStats(history.size(), urgent, pending, avgAck, top);
    }

    static ConsultationStats consultationStats(List<AppointmentDto> appointments, LocalDateTime now) {
        List<AppointmentDto> active = appointments.stream()
                .filter(a -> a.startAt() != null && !"ANNULE".equals(a.status())).toList();
        AppointmentDto next = active.stream().filter(a -> a.startAt().isAfter(now))
                .min(Comparator.comparing(AppointmentDto::startAt)).orElse(null);
        AppointmentDto last = active.stream().filter(a -> !a.startAt().isAfter(now))
                .max(Comparator.comparing(AppointmentDto::startAt)).orElse(null);
        return new ConsultationStats(appointments.size(), next, last);
    }

    /** Tendance : moyenne des 5 dernières parties comparée aux 5 précédentes (écart de 10 % ou plus). */
    static GameStats gameStats(List<GameSessionDto> sessions, LocalDateTime now) {
        List<GameSessionDto> sorted = sessions.stream().filter(s -> s.playedAt() != null)
                .sorted(Comparator.comparing(GameSessionDto::playedAt).reversed()).toList();
        int last30 = (int) sorted.stream().filter(s -> s.playedAt().isAfter(now.minusDays(30))).count();
        Double avg = sorted.isEmpty() ? null : sorted.stream().mapToInt(GameSessionDto::score).average().orElse(0);

        String trend = "INSUFFISANT";
        if (sorted.size() >= 6) {
            double recent = sorted.stream().limit(5).mapToInt(GameSessionDto::score).average().orElse(0);
            double before = sorted.stream().skip(5).limit(5).mapToInt(GameSessionDto::score).average().orElse(0);
            if (before == 0) {
                trend = recent > 0 ? "HAUSSE" : "STABLE";
            } else if (recent >= before * 1.1) {
                trend = "HAUSSE";
            } else if (recent <= before * 0.9) {
                trend = "BAISSE";
            } else {
                trend = "STABLE";
            }
        }
        return new GameStats(last30, avg == null ? null : Math.round(avg * 10) / 10.0, trend);
    }

    static List<String> alerts(List<ChildRequest> history, ConsultationStats consultations, GameStats games,
                               LocalDateTime now) {
        List<String> alerts = new ArrayList<>();
        long urgentOpen = history.stream()
                .filter(r -> r.getPriority() == RequestPriority.URGENT && r.getStatus() != RequestStatus.RESOLVED)
                .count();
        if (urgentOpen > 0) {
            alerts.add(urgentOpen + " demande(s) urgente(s) non résolue(s)");
        }
        long urgentThisWeek = history.stream()
                .filter(r -> r.getPriority() == RequestPriority.URGENT && r.getSentAt().isAfter(now.minusDays(7)))
                .count();
        if (consultations != null && consultations.nextAppointment() == null && urgentThisWeek >= 2) {
            alerts.add(urgentThisWeek + " demandes urgentes cette semaine et aucun rendez-vous prévu : planifier une consultation");
        }
        if (games != null && "BAISSE".equals(games.trend())) {
            alerts.add("Baisse des scores de jeu sur les 5 dernières parties");
        }
        boolean silent = history.stream().map(ChildRequest::getSentAt).filter(Objects::nonNull)
                .noneMatch(d -> d.isAfter(now.minusDays(7)));
        if (!history.isEmpty() && silent) {
            alerts.add("Aucune demande depuis 7 jours : vérifier l'accès de l'enfant à son tableau");
        }
        return alerts;
    }
}
