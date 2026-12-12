package com.example.communication_service.messaging;

import com.example.communication_service.messaging.CommunicationEvents.RequestSentEvent;
import com.example.communication_service.model.Board;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.repository.BoardRepository;
import com.example.communication_service.repository.PictogramRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Asynchrone 2 : après chaque demande, en arrière-plan, on met à jour la fréquence d'utilisation
 * des pictogrammes puis on réordonne le tableau de l'enfant : les plus utilisés passent en premier
 * pour qu'il les trouve plus vite (tableau adaptatif).
 */
@Component
public class RequestAnalyticsListener {

    private static final Logger log = LoggerFactory.getLogger(RequestAnalyticsListener.class);

    private final PictogramRepository pictograms;
    private final BoardRepository boards;

    public RequestAnalyticsListener(PictogramRepository pictograms, BoardRepository boards) {
        this.pictograms = pictograms;
        this.boards = boards;
    }

    @RabbitListener(queues = MessagingConfig.Q_REQUEST_ANALYTICS, containerFactory = MessagingConfig.JSON_LISTENER_FACTORY)
    public void onRequestSent(RequestSentEvent event) {
        List<Pictogram> used = pictograms.findAllById(event.pictogramIds());
        used.forEach(p -> p.setUsageCount(p.getUsageCount() + 1));
        pictograms.saveAll(used);

        boards.findById(event.boardId()).ifPresent(board -> {
            Map<String, Long> usage = pictograms.findAllById(board.getPictogramIds()).stream()
                    .collect(Collectors.toMap(Pictogram::getId, Pictogram::getUsageCount));
            List<String> reordered = reorderByUsage(board.getPictogramIds(), usage);
            if (!reordered.equals(board.getPictogramIds())) {
                board.setPictogramIds(reordered);
                board.setUpdatedAt(LocalDateTime.now());
                boards.save(board);
                log.info("[RabbitMQ] tableau {} réordonné selon l'usage : {}", board.getId(), reordered);
            }
        });
    }

    /** Tri stable par usage décroissant : à usage égal, l'ordre choisi par l'adulte est conservé. */
    static List<String> reorderByUsage(List<String> pictogramIds, Map<String, Long> usage) {
        List<String> sorted = new ArrayList<>(pictogramIds);
        sorted.sort(Comparator.comparing((String id) -> usage.getOrDefault(id, 0L)).reversed());
        return sorted;
    }
}
