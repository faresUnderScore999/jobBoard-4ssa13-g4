package com.example.communication_service.service;

import com.example.communication_service.model.Board;
import com.example.communication_service.model.ChildProgress;
import com.example.communication_service.model.Notification;
import com.example.communication_service.model.NotificationType;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.repository.BoardRepository;
import com.example.communication_service.repository.ChildProgressRepository;
import com.example.communication_service.repository.NotificationRepository;
import com.example.communication_service.repository.PictogramRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Logique métier appliquée aux messages reçus de consultation-service et game-service.
 * Les messages sont des textes au format "EVENT=...; cle=valeur; cle=valeur".
 */
@Service
public class ExternalEventService {

    /** Pictogramme ajouté au tableau pour que l'enfant puisse anticiper son rendez-vous. */
    static final String PICTOGRAMME_RENDEZ_VOUS = "rendez-vous";
    static final int BON_SCORE = 80;
    static final int SERIE_POUR_PROGRESSION = 3;

    private final NotificationRepository notifications;
    private final BoardRepository boards;
    private final PictogramRepository pictograms;
    private final ChildProgressRepository progress;

    public ExternalEventService(NotificationRepository notifications, BoardRepository boards,
                                PictogramRepository pictograms, ChildProgressRepository progress) {
        this.notifications = notifications;
        this.boards = boards;
        this.pictograms = pictograms;
        this.progress = progress;
    }

    /**
     * Rendez-vous confirmé : prévenir le parent et ajouter le pictogramme « rendez-vous »
     * aux tableaux de l'enfant (un enfant autiste a besoin d'anticiper les événements de sa journée).
     */
    public void rendezVousConfirme(String message) {
        Map<String, String> e = lire(message);
        String childId = e.get("childId");
        if (childId == null) {
            return;
        }
        notifications.save(Notification.of(childId, NotificationType.RDV_CONFIRME,
                "Rendez-vous confirmé avec " + e.getOrDefault("specialist", "le spécialiste") + " le "
                        + dateLisible(e.get("startAt"))
                        + ("EN_LIGNE".equals(e.get("mode")) ? " (en ligne)" : " (au cabinet)")
                        + ". Le pictogramme « rendez-vous » a été ajouté au tableau de l'enfant.",
                e.get("appointmentId")));

        Pictogram picto = pictograms.findFirstByLabelIgnoreCase(PICTOGRAMME_RENDEZ_VOUS).orElseGet(() -> {
            Pictogram p = new Pictogram();
            p.setLabel(PICTOGRAMME_RENDEZ_VOUS);
            p.setCategory(PictogramCategory.ACTIVITE);
            p.setLevel(1);
            return pictograms.save(p);
        });
        for (Board board : boards.findByChildId(childId)) {
            if (ajouterSiPlace(board, picto.getId())) {
                boards.save(board);
            }
        }
    }

    /** Rendez-vous annulé : une annulation tardive (moins de 24 h) est un changement de programme à préparer. */
    public void rendezVousAnnule(String message) {
        Map<String, String> e = lire(message);
        String childId = e.get("childId");
        if (childId == null) {
            return;
        }
        boolean tardive = Boolean.parseBoolean(e.get("lateCancellation"));
        notifications.save(Notification.of(childId, typeAnnulation(tardive),
                messageAnnulation(tardive, e.get("specialist"), dateLisible(e.get("startAt")), e.get("cancelReason")),
                e.get("appointmentId")));
    }

    /** Note de suivi partagée par le spécialiste : la transmettre au parent. */
    public void notePartagee(String message) {
        Map<String, String> e = lire(message);
        String childId = e.get("childId");
        if (childId == null) {
            return;
        }
        notifications.save(Notification.of(childId, NotificationType.NOTE_PARTAGEE,
                "Nouvelle note de suivi du spécialiste : « " + e.getOrDefault("preview", "") + " »",
                e.get("noteId")));
    }

    /** Partie jouée : 3 parties réussies d'affilée (score >= 80) = l'enfant progresse. */
    public void partieJouee(String message) {
        Map<String, String> e = lire(message);
        String childId = e.get("childId");
        if (childId == null || childId.isBlank() || "null".equals(childId)) {
            return;
        }
        int score = lireScore(e.get("score"));
        ChildProgress p = progress.findById(childId).orElseGet(() -> new ChildProgress(childId));
        int serie = serieSuivante(p.getConsecutiveHighScores(), score);
        if (serie >= SERIE_POUR_PROGRESSION) {
            notifications.save(Notification.of(childId, NotificationType.PROGRESSION,
                    SERIE_POUR_PROGRESSION + " parties réussies d'affilée (score ≥ " + BON_SCORE
                            + ") : l'enfant progresse. Vous pouvez adapter son tableau à son niveau.",
                    e.get("sessionId")));
            serie = 0;
        }
        p.setConsecutiveHighScores(serie);
        p.setLastScore(score);
        p.setUpdatedAt(LocalDateTime.now());
        progress.save(p);
    }

    // ----- Règles métier (testées unitairement) -----

    static Map<String, String> lire(String message) {
        Map<String, String> champs = new LinkedHashMap<>();
        if (message == null) {
            return champs;
        }
        for (String partie : message.split(";")) {
            int egal = partie.indexOf('=');
            if (egal > 0) {
                champs.put(partie.substring(0, egal).trim(), partie.substring(egal + 1).trim());
            }
        }
        return champs;
    }

    /** "2026-12-10T10:00" -> "10/12/2026 à 10:00". */
    static String dateLisible(String date) {
        if (date == null || date.length() < 16 || date.charAt(10) != 'T') {
            return date;
        }
        return date.substring(8, 10) + "/" + date.substring(5, 7) + "/" + date.substring(0, 4)
                + " à " + date.substring(11, 16);
    }

    static boolean ajouterSiPlace(Board board, String pictogramId) {
        if (board.getPictogramIds().contains(pictogramId)
                || board.getPictogramIds().size() >= Board.maxItemsForLevel(board.getLevel())) {
            return false;
        }
        board.getPictogramIds().add(pictogramId);
        board.setUpdatedAt(LocalDateTime.now());
        return true;
    }

    static NotificationType typeAnnulation(boolean tardive) {
        return tardive ? NotificationType.CHANGEMENT_PROGRAMME : NotificationType.RDV_ANNULE;
    }

    static String messageAnnulation(boolean tardive, String specialiste, String date, String motif) {
        String base = "Rendez-vous du " + date + " avec " + (specialiste == null ? "le spécialiste" : specialiste)
                + " annulé" + (motif == null || motif.isBlank() ? "" : " (motif : " + motif + ")");
        return tardive
                ? base + ". Annulation de dernière minute : préparez l'enfant à ce changement de programme."
                : base + ".";
    }

    /** Une partie réussie prolonge la série, une partie ratée la remet à zéro. */
    static int serieSuivante(int serieActuelle, int score) {
        return score >= BON_SCORE ? serieActuelle + 1 : 0;
    }

    static int lireScore(String score) {
        try {
            return Integer.parseInt(score.trim());
        } catch (RuntimeException ex) {
            return 0;
        }
    }
}
