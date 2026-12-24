
package tn.esprit.tic.ssa.resourceservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import tn.esprit.tic.ssa.resourceservice.model.Resource;
import tn.esprit.tic.ssa.resourceservice.model.ResourceType;
import tn.esprit.tic.ssa.resourceservice.repository.CategoryRepository;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceRepository;
import tn.esprit.tic.ssa.resourceservice.repository.TagRepository;

import tn.esprit.tic.ssa.resourceservice.event.ResourceCreatedEvent;
import tn.esprit.tic.ssa.resourceservice.publisher.ResourceEventPublisher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ResourceService {

    private final ResourceEventPublisher resourceEventPublisher;
    private final ResourceRepository repository;
    private final MongoTemplate mongoTemplate;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;

    // Rechercher les ressources avec filtres
    public List<Resource> findAll(
            String categoryId,
            ResourceType type,
            String title) {

        var criteria = new Criteria();
        var filters = new ArrayList<Criteria>();

        if (categoryId != null && !categoryId.isBlank()) {
            filters.add(
                    Criteria.where("categoryId").is(categoryId)
            );
        }

        if (type != null) {
            filters.add(
                    Criteria.where("type").is(type)
            );
        }

        if (title != null && !title.isBlank()) {
            filters.add(
                    Criteria.where("title")
                            .regex(Pattern.quote(title), "i")
            );
        }

        if (!filters.isEmpty()) {
            criteria.andOperator(
                    filters.toArray(Criteria[]::new)
            );
        }

        return mongoTemplate.find(
                new Query(criteria),
                Resource.class
        );
    }

    // Rechercher une ressource par ID
    public Resource findById(String id) {

        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ressource introuvable : " + id
                ));
    }

    // F7 : Creer une ressource et publier un evenement
    public Resource create(Resource resource) {

        checkReferences(resource);

        resource.setCreatedAt(LocalDateTime.now());
        resource.setId(null);

        // Enregistrement dans MongoDB
        Resource savedResource = repository.save(resource);

        // Creation de l'evenement RabbitMQ
        ResourceCreatedEvent event = new ResourceCreatedEvent(
                savedResource.getId(),
                savedResource.getTitle(),
                savedResource.getType() != null
                        ? savedResource.getType().toString()
                        : null,
                savedResource.getLevel() != null
                        ? savedResource.getLevel().toString()
                        : null,
                savedResource.getAgeMin(),
                savedResource.getAgeMax(),
                savedResource.getCreatedAt()
        );

        // Publication automatique de resource.created
        resourceEventPublisher.publishResourceCreated(event);

        return savedResource;
    }

    // Modifier une ressource
    public Resource update(String id, Resource resource) {

        Resource existing = findById(id);

        resource.setCreatedAt(existing.getCreatedAt());

        checkReferences(resource);

        resource.setId(id);

        return repository.save(resource);
    }

    // Supprimer une ressource
    public void delete(String id) {

        findById(id);

        repository.deleteById(id);
    }

    // Verification des references
    private void checkReferences(Resource resource) {

        if (resource.getAgeMin() > resource.getAgeMax()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ageMin doit etre inferieur ou egal a ageMax"
            );
        }

        if (resource.getCategoryId() != null
                && !categoryRepository.existsById(
                resource.getCategoryId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Catégorie inexistante : "
                            + resource.getCategoryId()
            );
        }

        if (resource.getTagIds() != null) {

            for (String tagId : resource.getTagIds()) {

                if (tagId == null
                        || tagId.isBlank()
                        || !tagRepository.existsById(tagId)) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Tag inexistant : " + tagId
                    );
                }
            }
        }
    }
}
