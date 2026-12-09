package com.example.communication_service.integration;

import com.example.communication_service.client.RemoteDtos.ResourceDto;
import com.example.communication_service.client.RemoteDtos.ResourceFileDto;
import com.example.communication_service.client.ResourceClient;
import com.example.communication_service.exception.BusinessException;
import com.example.communication_service.exception.ConflictException;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.repository.PictogramRepository;
import org.springframework.stereotype.Service;

/**
 * Synchrone (1 service) : transformer une ressource IMAGE du resource-service en pictogramme CAA.
 * Le niveau de difficulté de la ressource devient le niveau de complexité du pictogramme.
 */
@Service
public class ResourceImportService {

    private final ResourceClient resourceClient;
    private final PictogramRepository pictograms;

    public ResourceImportService(ResourceClient resourceClient, PictogramRepository pictograms) {
        this.resourceClient = resourceClient;
        this.pictograms = pictograms;
    }

    public Pictogram importFromResource(String resourceId, PictogramCategory category) {
        if (pictograms.existsByResourceId(resourceId)) {
            throw new ConflictException("La ressource " + resourceId + " a déjà été importée comme pictogramme");
        }
        ResourceDto resource = RemoteCall.call("resource-service", "Ressource introuvable : " + resourceId,
                () -> resourceClient.getResource(resourceId));

        if (!"IMAGE".equals(resource.type())) {
            throw new BusinessException("Seule une ressource de type IMAGE peut devenir un pictogramme (type reçu : "
                    + resource.type() + ")");
        }

        Pictogram p = new Pictogram();
        p.setLabel(resource.title());
        p.setCategory(category == null ? PictogramCategory.ACTIVITE : category);
        p.setImageUrl(imageUrlOf(resource));
        p.setResourceId(resource.id());
        p.setLevel(levelOf(resource.level()));
        return pictograms.save(p);
    }

    static String imageUrlOf(ResourceDto resource) {
        if (resource.files() == null) {
            throw new BusinessException("La ressource ne contient aucun fichier image");
        }
        return resource.files().stream()
                .filter(f -> f.url() != null && !f.url().isBlank())
                .filter(f -> f.type() == null || "IMAGE".equals(f.type()))
                .map(ResourceFileDto::url)
                .findFirst()
                .orElseThrow(() -> new BusinessException("La ressource ne contient aucun fichier image"));
    }

    /** FACILE -> 1, MOYEN -> 2, DIFFICILE -> 3 (FACILE par défaut). */
    static int levelOf(String resourceLevel) {
        if ("DIFFICILE".equals(resourceLevel)) {
            return 3;
        }
        return "MOYEN".equals(resourceLevel) ? 2 : 1;
    }
}
