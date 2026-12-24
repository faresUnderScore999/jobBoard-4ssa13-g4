package com.example.communication_service.service;

import com.example.communication_service.dto.PictogramRequest;
import com.example.communication_service.exception.ConflictException;
import com.example.communication_service.exception.NotFoundException;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.repository.BoardRepository;
import com.example.communication_service.repository.PictogramRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class PictogramService {

    private final PictogramRepository pictograms;
    private final BoardRepository boards;

    public PictogramService(PictogramRepository pictograms, BoardRepository boards) {
        this.pictograms = pictograms;
        this.boards = boards;
    }

    public List<Pictogram> findAll(PictogramCategory category, List<String> ids) {
        if (ids != null && !ids.isEmpty()) {
            return findAllInOrder(ids);
        }
        return category != null ? pictograms.findByCategory(category) : pictograms.findAll();
    }

    public Pictogram get(String id) {
        return pictograms.findById(id)
                .orElseThrow(() -> new NotFoundException("Pictogramme introuvable : " + id));
    }

    /** Retourne les pictogrammes dans l'ordre demandé ; échoue si l'un d'eux n'existe pas. */
    public List<Pictogram> findAllInOrder(List<String> ids) {
        Map<String, Pictogram> byId = pictograms.findAllById(ids).stream()
                .collect(Collectors.toMap(Pictogram::getId, Function.identity()));
        return ids.stream().map(id -> {
            Pictogram p = byId.get(id);
            if (p == null) {
                throw new NotFoundException("Pictogramme introuvable : " + id);
            }
            return p;
        }).toList();
    }

    public Pictogram create(PictogramRequest request) {
        Pictogram p = new Pictogram();
        apply(p, request);
        return pictograms.save(p);
    }

    public Pictogram update(String id, PictogramRequest request) {
        Pictogram p = get(id);
        apply(p, request);
        return pictograms.save(p);
    }

    public void delete(String id) {
        get(id);
        if (boards.existsByPictogramIdsContaining(id)) {
            throw new ConflictException("Pictogramme utilisé dans au moins un tableau : retirez-le d'abord des tableaux");
        }
        pictograms.deleteById(id);
    }

    private void apply(Pictogram p, PictogramRequest request) {
        p.setLabel(request.label().trim());
        p.setCategory(request.category());
        p.setImageUrl(request.imageUrl());
        p.setLevel(request.level() == 0 ? 1 : request.level());
    }
}
