package com.example.communication_service.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.communication_service.client.RemoteDtos.AppointmentDto;
import com.example.communication_service.client.RemoteDtos.CompetenceDto;
import com.example.communication_service.client.RemoteDtos.GameSessionDto;
import com.example.communication_service.client.RemoteDtos.ResourceDto;
import com.example.communication_service.client.RemoteDtos.ResourceFileDto;
import com.example.communication_service.exception.BusinessException;
import com.example.communication_service.model.ChildRequest;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.RequestPriority;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class IntegrationRulesTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);

    @Test
    void masteryDecidesBoardLevel() {
        assertThat(BoardAdaptationService.levelForMastery(25)).isEqualTo(1);
        assertThat(BoardAdaptationService.levelForMastery(55)).isEqualTo(2);
        assertThat(BoardAdaptationService.levelForMastery(85)).isEqualTo(3);
        assertThat(BoardAdaptationService.averageMastery(List.of(
                new CompetenceDto(1L, 7L, "langage", 30), new CompetenceDto(2L, 7L, "motricité", 61)))).isEqualTo(46);
    }

    @Test
    void resourceLevelAndImageAreMapped() {
        assertThat(ResourceImportService.levelOf("DIFFICILE")).isEqualTo(3);
        assertThat(ResourceImportService.levelOf(null)).isEqualTo(1);
        ResourceDto withImage = new ResourceDto("r1", "Manger", null, "IMAGE", "FACILE", 3, 8,
                List.of(new ResourceFileDto("doc.pdf", "http://x/doc.pdf", "DOCUMENT"),
                        new ResourceFileDto("manger.png", "http://x/manger.png", "IMAGE")));
        assertThat(ResourceImportService.imageUrlOf(withImage)).isEqualTo("http://x/manger.png");
        ResourceDto noFile = new ResourceDto("r2", "Vide", null, "IMAGE", "FACILE", 3, 8, List.of());
        assertThatThrownBy(() -> ResourceImportService.imageUrlOf(noFile)).isInstanceOf(BusinessException.class);
    }

    @Test
    void gameTrendComparesLastFiveWithPreviousFive() {
        List<GameSessionDto> sessions = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int score = i < 5 ? 40 : 80; // i = 0..4 : parties récentes, scores plus bas
            sessions.add(new GameSessionDto((long) i, "7", score, NOW.minusDays(i), 1L, null));
        }
        assertThat(ChildReportService.gameStats(sessions, NOW).trend()).isEqualTo("BAISSE");
        assertThat(ChildReportService.gameStats(sessions.subList(0, 3), NOW).trend()).isEqualTo("INSUFFISANT");
    }

    @Test
    void nextAppointmentIgnoresCancelled() {
        AppointmentDto cancelled = new AppointmentDto("a", "7", NOW.plusDays(1), null, "PRESENTIEL", "ANNULE", null, null);
        AppointmentDto confirmed = new AppointmentDto("b", "7", NOW.plusDays(3), null, "PRESENTIEL", "CONFIRME", null, null);
        assertThat(ChildReportService.consultationStats(List.of(cancelled, confirmed), NOW).nextAppointment().id())
                .isEqualTo("b");
    }

    @Test
    void urgentRequestsWithoutAppointmentRaiseAlert() {
        List<ChildRequest> history = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            ChildRequest r = new ChildRequest();
            r.setPriority(RequestPriority.URGENT);
            r.setSentAt(NOW.minusDays(i));
            history.add(r);
        }
        List<String> alerts = ChildReportService.alerts(history,
                new ChildReportService.ConsultationStats(0, null, null), null, NOW);
        assertThat(alerts).anyMatch(a -> a.contains("non résolue"));
        assertThat(alerts).anyMatch(a -> a.contains("planifier une consultation"));
    }

    @Test
    void scheduleUsesMostSpecificPictogram() {
        Pictogram piscine = new Pictogram();
        piscine.setLabel("piscine");
        Pictogram sortie = new Pictogram();
        sortie.setLabel("sortie");
        assertThat(DailyScheduleService.bestMatch(List.of(sortie, piscine), "Sortie à la piscine", null))
                .get().extracting(Pictogram::getLabel).isEqualTo("piscine");
        assertThat(DailyScheduleService.isCancelled("ANNULEE")).isTrue();
    }
}
