package com.example.communication_service.controller;

import com.example.communication_service.dto.StatusUpdate;
import com.example.communication_service.model.ChildRequest;
import com.example.communication_service.service.ChildRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/communications/requests")
@Tag(name = "Demandes", description = "Demandes envoyées par les enfants")
public class ChildRequestController {

    private final ChildRequestService service;

    public ChildRequestController(ChildRequestService service) {
        this.service = service;
    }

    @GetMapping("/child/{childId}")
    @Operation(summary = "Historique des demandes d'un enfant (plus récentes d'abord)")
    public List<ChildRequest> history(@PathVariable String childId) {
        return service.history(childId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une demande")
    public ChildRequest get(@PathVariable String id) {
        return service.get(id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Faire avancer le statut", description = "SENT -> ACKNOWLEDGED -> RESOLVED, sans retour en arrière.")
    public ChildRequest updateStatus(@PathVariable String id, @Valid @RequestBody StatusUpdate update) {
        return service.updateStatus(id, update.status());
    }
}
