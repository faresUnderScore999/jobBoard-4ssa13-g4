package com.example.communication_service.integration;

import com.example.communication_service.client.ConsultationClient;
import com.example.communication_service.client.EventClient;
import com.example.communication_service.client.RemoteDtos.AppointmentDto;
import com.example.communication_service.client.RemoteDtos.EventDto;
import com.example.communication_service.client.RemoteDtos.RegistrationDto;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.repository.PictogramRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Synchrone (2 services : consultation-service + event-server) : emploi du temps visuel de la journée
 * (séquentiel imagé, très utilisé avec les enfants autistes pour anticiper les changements).
 * Chaque rendez-vous / événement est associé au pictogramme le plus pertinent de la bibliothèque.
 */
@Service
public class DailyScheduleService {

    public enum ItemType { RENDEZ_VOUS, EVENEMENT }

    public record PictogramRef(String id, String label, String imageUrl) {
        static PictogramRef of(Pictogram p) {
            return p == null ? null : new PictogramRef(p.getId(), p.getLabel(), p.getImageUrl());
        }
    }

    public record ScheduleItem(LocalDateTime start, LocalDateTime end, ItemType type, String title,
                               String place, PictogramRef pictogram) {
    }

    public record DailySchedule(String childId, LocalDate date, List<ScheduleItem> items) {
    }

    private final ConsultationClient consultationClient;
    private final EventClient eventClient;
    private final PictogramRepository pictograms;

    public DailyScheduleService(ConsultationClient consultationClient, EventClient eventClient,
                                PictogramRepository pictograms) {
        this.consultationClient = consultationClient;
        this.eventClient = eventClient;
        this.pictograms = pictograms;
    }

    public DailySchedule schedule(String childId, LocalDate date) {
        List<Pictogram> library = new ArrayList<>(pictograms.findByCategory(PictogramCategory.ACTIVITE));
        library.addAll(pictograms.findByCategory(PictogramCategory.LIEU));
        library.addAll(pictograms.findByCategory(PictogramCategory.PERSONNE));

        List<ScheduleItem> items = new ArrayList<>();

        List<AppointmentDto> appointments = RemoteCall.call("consultation-service", "Rendez-vous introuvables",
                () -> consultationClient.appointmentsOfChild(childId));
        for (AppointmentDto a : appointments) {
            if (a.startAt() == null || !a.startAt().toLocalDate().equals(date) || "ANNULE".equals(a.status())) {
                continue;
            }
            String title = a.specialist() != null && a.specialist().specialty() != null
                    ? "Rendez-vous " + a.specialist().specialty().toLowerCase(Locale.ROOT)
                    : "Rendez-vous";
            Pictogram picto = bestMatch(library, title, a.reason()).orElse(bestMatch(library, "rendez-vous", "docteur").orElse(null));
            items.add(new ScheduleItem(a.startAt(), a.endAt(), ItemType.RENDEZ_VOUS, title,
                    "EN_LIGNE".equals(a.mode()) ? "En ligne" : "Cabinet", PictogramRef.of(picto)));
        }

        List<RegistrationDto> registrations = RemoteCall.call("event-server", "Inscriptions introuvables",
                eventClient::allRegistrations);
        for (RegistrationDto r : registrations) {
            if (!childId.equals(r.userId()) || r.eventId() == null || isCancelled(r.status())) {
                continue;
            }
            EventDto e = RemoteCall.call("event-server", "Événement introuvable : " + r.eventId(),
                    () -> eventClient.getEvent(r.eventId()));
            if (e.startAt() == null || !e.startAt().toLocalDate().equals(date)) {
                continue;
            }
            Pictogram picto = bestMatch(library, e.title(), e.location()).orElse(null);
            items.add(new ScheduleItem(e.startAt(), null, ItemType.EVENEMENT, e.title(), e.location(),
                    PictogramRef.of(picto)));
        }

        items.sort(Comparator.comparing(ScheduleItem::start));
        return new DailySchedule(childId, date, items);
    }

    static boolean isCancelled(String status) {
        return status != null && status.toUpperCase(Locale.ROOT).startsWith("ANNUL")
                || "CANCELLED".equalsIgnoreCase(status);
    }

    /** Pictogramme dont le libellé apparaît dans le titre ou le lieu (le libellé le plus long l'emporte). */
    static Optional<Pictogram> bestMatch(List<Pictogram> library, String... texts) {
        StringBuilder haystack = new StringBuilder();
        for (String t : texts) {
            if (t != null) {
                haystack.append(' ').append(t.toLowerCase(Locale.ROOT));
            }
        }
        String h = haystack.toString();
        return library.stream()
                .filter(p -> p.getLabel() != null && !p.getLabel().isBlank())
                .filter(p -> h.contains(p.getLabel().toLowerCase(Locale.ROOT)))
                .max(Comparator.comparingInt(p -> p.getLabel().length()));
    }
}
