package com.example.communication_service.controller;

import com.example.communication_service.dto.PictogramRequest;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.service.PictogramService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/communications/pictograms")
@Tag(name = "Pictogrammes", description = "Bibliothèque de pictogrammes CAA")
public class PictogramController {

    private final PictogramService service;

    @Value("${eureka.instance.instance-id}")
    private String instanceId;

    public PictogramController(PictogramService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister les pictogrammes", description = "Filtre optionnel par catégorie ou par liste d'identifiants (?ids=a,b,c).")
    public List<Pictogram> list(@RequestParam(required = false) PictogramCategory category,
                                @RequestParam(required = false) List<String> ids) {
        return service.findAll(category, ids);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un pictogramme")
    public Pictogram get(@PathVariable String id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un pictogramme")
    public Pictogram create(@Valid @RequestBody PictogramRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un pictogramme")
    public Pictogram update(@PathVariable String id, @Valid @RequestBody PictogramRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un pictogramme", description = "Refusé (409) si le pictogramme est utilisé dans un tableau.")
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    @GetMapping("/instance")
    @Operation(summary = "Identifiant de l'instance", description = "Test du load balancing via la gateway.")
    public String instance() {
        return instanceId;
    }
}
