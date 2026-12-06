package com.example.communication_service;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/communications/pictograms")
@Tag(name = "Pictogrammes", description = "Gestion des pictogrammes de communication de l'enfant")
public class PictogramController {

    @Value("${server.port}")
    private String port;

    @GetMapping
    @Operation(summary = "Lister les pictogrammes",
            description = "Retourne la liste des pictogrammes disponibles.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée avec succès"),
            @ApiResponse(responseCode = "500", description = "Erreur interne du serveur")
    })
    public List<String> all() {
        return List.of("manger", "boire", "jouer");
    }

    @GetMapping("/instance")
    @Operation(summary = "Port de l'instance",
            description = "Retourne le port de l'instance qui a traité la requête (test du load balancing).")
    @ApiResponse(responseCode = "200", description = "Port de l'instance")
    public String instance() {
        return "communication-service:" + port;
    }
}
