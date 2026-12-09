package com.example.communication_service.controller;

import com.example.communication_service.integration.BoardAdaptationService;
import com.example.communication_service.integration.BoardAdaptationService.AdaptationResult;
import com.example.communication_service.integration.ChildReportService;
import com.example.communication_service.integration.ChildReportService.ChildReport;
import com.example.communication_service.integration.DailyScheduleService;
import com.example.communication_service.integration.DailyScheduleService.DailySchedule;
import com.example.communication_service.integration.ResourceImportService;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Fonctionnalités synchrones (OpenFeign) qui communiquent avec les autres microservices. */
@RestController
@RequestMapping("/communications")
@Tag(name = "Communication synchrone", description = "Appels OpenFeign vers resource, cours, consultation, game et event")
public class IntegrationController {

    private final ResourceImportService resourceImportService;
    private final BoardAdaptationService boardAdaptationService;
    private final ChildReportService childReportService;
    private final DailyScheduleService dailyScheduleService;

    public IntegrationController(ResourceImportService resourceImportService,
                                 BoardAdaptationService boardAdaptationService,
                                 ChildReportService childReportService,
                                 DailyScheduleService dailyScheduleService) {
        this.resourceImportService = resourceImportService;
        this.boardAdaptationService = boardAdaptationService;
        this.childReportService = childReportService;
        this.dailyScheduleService = dailyScheduleService;
    }

    @PostMapping("/pictograms/import/{resourceId}")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "[resource-service] Importer une ressource IMAGE comme pictogramme",
            description = "Refuse les ressources non IMAGE (400) et les doublons (409). Niveau FACILE/MOYEN/DIFFICILE -> 1/2/3.")
    public Pictogram importFromResource(@PathVariable String resourceId,
                                        @RequestParam(required = false) PictogramCategory category) {
        return resourceImportService.importFromResource(resourceId, category);
    }

    @PostMapping("/boards/{id}/adapt-to-mastery")
    @Operation(summary = "[cours-service] Adapter le niveau du tableau à la maîtrise de l'enfant",
            description = "Maîtrise moyenne < 40 % -> niveau 1, < 70 % -> niveau 2, sinon 3. Retire les pictogrammes trop complexes.")
    public AdaptationResult adaptToMastery(@PathVariable String id) {
        return boardAdaptationService.adaptToMastery(id);
    }

    @GetMapping("/children/{childId}/report")
    @Operation(summary = "[consultation-service + game-service] Bilan de communication pour le spécialiste",
            description = "Statistiques des demandes, prochain rendez-vous, tendance des jeux et alertes métier.")
    public ChildReport report(@PathVariable String childId) {
        return childReportService.report(childId);
    }

    @GetMapping("/children/{childId}/schedule")
    @Operation(summary = "[consultation-service + event-server] Emploi du temps visuel de la journée",
            description = "Rendez-vous et événements du jour, triés par heure, chacun avec son pictogramme.")
    public DailySchedule schedule(@PathVariable String childId,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return dailyScheduleService.schedule(childId, date == null ? LocalDate.now() : date);
    }
}
