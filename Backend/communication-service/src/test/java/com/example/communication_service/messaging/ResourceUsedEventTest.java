package com.example.communication_service.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.communication_service.dto.ChildRequestCreate;
import com.example.communication_service.messaging.CommunicationEvents.ResourceUsedEvent;
import com.example.communication_service.model.Board;
import com.example.communication_service.model.ChildRequest;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.repository.ChildRequestRepository;
import com.example.communication_service.service.BoardService;
import com.example.communication_service.service.ChildRequestService;
import com.example.communication_service.service.PictogramService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/** Message asynchrone vers un autre microservice : resource-service. */
class ResourceUsedEventTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    @Test
    void pictogrammeIssuDUneRessourcePrevientResourceService() {
        envoyerDemande("res1");

        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq("resource.exchange"), eq("resource.consulted"), message.capture(),
                any(MessagePostProcessor.class));
        ResourceUsedEvent event = (ResourceUsedEvent) message.getValue();
        assertThat(event.resourceId()).isEqualTo("res1");
        assertThat(event.childId()).isEqualTo("1");
        assertThat(event.consultationId()).isEqualTo("r1-res1");
    }

    @Test
    void pictogrammeSansRessourceNePublieRienVersResourceService() {
        envoyerDemande(null);

        verify(rabbitTemplate, never()).convertAndSend(eq("resource.exchange"), anyString(), any(Object.class),
                any(MessagePostProcessor.class));
    }

    private void envoyerDemande(String resourceId) {
        Pictogram pictogram = new Pictogram();
        pictogram.setId("p1");
        pictogram.setLabel("manger");
        pictogram.setCategory(PictogramCategory.BESOIN);
        pictogram.setResourceId(resourceId);
        Board board = new Board();
        board.setId("b1");
        board.setChildId("1");
        board.setPictogramIds(List.of("p1"));

        ChildRequestRepository requests = mock(ChildRequestRepository.class);
        when(requests.save(any(ChildRequest.class))).thenAnswer(call -> {
            ChildRequest request = call.getArgument(0);
            request.setId("r1");
            return request;
        });
        BoardService boards = mock(BoardService.class);
        when(boards.get("b1")).thenReturn(board);
        PictogramService pictograms = mock(PictogramService.class);
        when(pictograms.findAllInOrder(List.of("p1"))).thenReturn(List.of(pictogram));

        new ChildRequestService(requests, boards, pictograms, new CommunicationEventPublisher(rabbitTemplate))
                .send("b1", new ChildRequestCreate("1", List.of("p1")));
    }
}
