package com.example.communication_service.service;

import com.example.communication_service.dto.ChildRequestCreate;
import com.example.communication_service.exception.BusinessException;
import com.example.communication_service.exception.NotFoundException;
import com.example.communication_service.model.Board;
import com.example.communication_service.model.ChildRequest;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.model.RequestPriority;
import com.example.communication_service.model.RequestStatus;
import com.example.communication_service.repository.ChildRequestRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ChildRequestService {

    private final ChildRequestRepository requests;
    private final BoardService boardService;
    private final PictogramService pictogramService;

    public ChildRequestService(ChildRequestRepository requests, BoardService boardService,
                               PictogramService pictogramService) {
        this.requests = requests;
        this.boardService = boardService;
        this.pictogramService = pictogramService;
    }

    public ChildRequest send(String boardId, ChildRequestCreate create) {
        Board board = boardService.get(boardId);
        if (!board.getChildId().equals(create.childId())) {
            throw new BusinessException("Ce tableau n'appartient pas à l'enfant " + create.childId());
        }
        for (String id : create.pictogramIds()) {
            if (!board.getPictogramIds().contains(id)) {
                throw new BusinessException("Le pictogramme " + id + " ne fait pas partie de ce tableau");
            }
        }
        List<Pictogram> used = pictogramService.findAllInOrder(create.pictogramIds());

        ChildRequest request = new ChildRequest();
        request.setBoardId(boardId);
        request.setChildId(create.childId());
        request.setPictogramIds(create.pictogramIds());
        request.setSentence(buildSentence(used));
        request.setPriority(priorityOf(used));
        return requests.save(request);
    }

    public List<ChildRequest> history(String childId) {
        return requests.findByChildIdOrderBySentAtDesc(childId);
    }

    public ChildRequest get(String id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("Demande introuvable : " + id));
    }

    public ChildRequest updateStatus(String id, RequestStatus next) {
        ChildRequest request = get(id);
        if (!request.getStatus().canMoveTo(next)) {
            throw new BusinessException("Transition impossible : " + request.getStatus() + " -> " + next);
        }
        request.setStatus(next);
        if (next == RequestStatus.ACKNOWLEDGED) {
            request.setAcknowledgedAt(LocalDateTime.now());
        } else if (next == RequestStatus.RESOLVED) {
            request.setResolvedAt(LocalDateTime.now());
        }
        return requests.save(request);
    }

    /** "je" + "vouloir" + "boire" -> "Je vouloir boire" : phrase lisible par l'adulte. */
    static String buildSentence(List<Pictogram> pictograms) {
        String sentence = pictograms.stream().map(Pictogram::getLabel).collect(Collectors.joining(" ")).trim();
        return sentence.isEmpty() ? sentence : Character.toUpperCase(sentence.charAt(0)) + sentence.substring(1);
    }

    /** Une demande contenant un pictogramme d'urgence (douleur, aide...) est prioritaire. */
    static RequestPriority priorityOf(List<Pictogram> pictograms) {
        return pictograms.stream().anyMatch(p -> p.getCategory() == PictogramCategory.URGENCE)
                ? RequestPriority.URGENT : RequestPriority.NORMAL;
    }
}
