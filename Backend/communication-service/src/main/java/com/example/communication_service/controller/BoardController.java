package com.example.communication_service.controller;

import com.example.communication_service.dto.BoardItemsRequest;
import com.example.communication_service.dto.BoardRequest;
import com.example.communication_service.dto.BoardView;
import com.example.communication_service.dto.ChildRequestCreate;
import com.example.communication_service.model.ChildRequest;
import com.example.communication_service.service.BoardService;
import com.example.communication_service.service.ChildRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/communications/boards")
@Tag(name = "Tableaux", description = "Tableaux de communication des enfants")
public class BoardController {

    private final BoardService boardService;
    private final ChildRequestService requestService;

    public BoardController(BoardService boardService, ChildRequestService requestService) {
        this.boardService = boardService;
        this.requestService = requestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un tableau", description = "Taille max : 8 / 16 / 32 cases selon le niveau 1 / 2 / 3.")
    public BoardView create(@Valid @RequestBody BoardRequest request) {
        return boardService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un tableau avec ses pictogrammes")
    public BoardView get(@PathVariable String id) {
        return boardService.view(id);
    }

    @GetMapping("/child/{childId}")
    @Operation(summary = "Tableaux d'un enfant")
    public List<BoardView> byChild(@PathVariable String childId) {
        return boardService.findByChild(childId);
    }

    @PutMapping("/{id}/items")
    @Operation(summary = "Modifier les pictogrammes (et leur ordre) du tableau")
    public BoardView updateItems(@PathVariable String id, @Valid @RequestBody BoardItemsRequest request) {
        return boardService.updateItems(id, request.pictogramIds());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un tableau")
    public void delete(@PathVariable String id) {
        boardService.delete(id);
    }

    @PostMapping("/{id}/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envoyer une demande (enfant)",
            description = "Construit la phrase à partir des pictogrammes ; URGENT si un pictogramme de catégorie URGENCE est utilisé.")
    public ChildRequest sendRequest(@PathVariable String id, @Valid @RequestBody ChildRequestCreate request) {
        return requestService.send(id, request);
    }
}
