package com.example.communication_service.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.communication_service.model.Board;
import com.example.communication_service.model.NotificationType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ExternalEventServiceTest {

    @Test
    void litLeMessageDeConsultation() {
        Map<String, String> e = ExternalEventService.lire(
                "EVENT=ConsultationConfirmed; appointmentId=a1; childId=1; specialist=Sana Ben Salah; mode=PRESENTIEL; startAt=2026-12-10T10:00");
        assertThat(e).containsEntry("EVENT", "ConsultationConfirmed")
                .containsEntry("childId", "1")
                .containsEntry("specialist", "Sana Ben Salah");
        assertThat(ExternalEventService.dateLisible(e.get("startAt"))).isEqualTo("10/12/2026 à 10:00");
    }

    @Test
    void annulationTardiveEstUnChangementDeProgramme() {
        assertThat(ExternalEventService.typeAnnulation(true)).isEqualTo(NotificationType.CHANGEMENT_PROGRAMME);
        assertThat(ExternalEventService.typeAnnulation(false)).isEqualTo(NotificationType.RDV_ANNULE);
        assertThat(ExternalEventService.messageAnnulation(true, "Sana", "10/12/2026 à 10:00", "maladie"))
                .contains("motif : maladie").contains("préparez l'enfant");
    }

    @Test
    void pictogrammeRendezVousAjouteUneSeuleFoisEtSiPlace() {
        Board board = new Board();
        board.setLevel(1);
        board.setPictogramIds(new ArrayList<>(List.of("a", "b")));
        assertThat(ExternalEventService.ajouterSiPlace(board, "rdv")).isTrue();
        assertThat(ExternalEventService.ajouterSiPlace(board, "rdv")).isFalse();

        Board plein = new Board();
        plein.setLevel(1);
        plein.setPictogramIds(new ArrayList<>(List.of("1", "2", "3", "4", "5", "6", "7", "8")));
        assertThat(ExternalEventService.ajouterSiPlace(plein, "rdv")).isFalse();
    }

    @Test
    void serieAugmenteSiBonScoreSinonRepartAZero() {
        assertThat(ExternalEventService.serieSuivante(2, 85)).isEqualTo(3);
        assertThat(ExternalEventService.serieSuivante(2, 40)).isZero();
        assertThat(ExternalEventService.lireScore("abc")).isZero();
    }
}
