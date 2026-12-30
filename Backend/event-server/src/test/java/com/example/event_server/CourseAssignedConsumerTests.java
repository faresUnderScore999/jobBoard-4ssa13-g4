package com.example.event_server;

import com.example.event_server.consumer.CourseAssignedConsumer;
import com.example.event_server.entity.Event;
import com.example.event_server.entity.EventType;
import com.example.event_server.repository.EventRepository;
import com.example.event_server.repository.EventTypeRepository;
import com.example.event_server.service.CourseAssignmentEventService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseAssignedConsumerTests {
    private final EventRepository events = mock(EventRepository.class);
    private final EventTypeRepository types = mock(EventTypeRepository.class);
    private final CourseAssignedConsumer consumer = new CourseAssignedConsumer(
            new CourseAssignmentEventService(events, types, ZoneId.of("Africa/Tunis")));

    @Test
    void recordsOneLinkedEventOnRedelivery() {
        var type = new EventType();
        when(types.findFirstByNameOrderByIdAsc("Course assignment")).thenReturn(Optional.of(type));
        when(events.existsByCourseAssignmentId(10L)).thenReturn(false, true);
        String payload = """
                {"assignmentId":10,"courseId":3,"childId":5}
                """;
        consumer.receive(payload);
        consumer.receive(payload);

        var saved = ArgumentCaptor.forClass(Event.class);
        verify(events).save(saved.capture());
        var event = saved.getValue();
        assertEquals(10L, event.getCourseAssignmentId());
        assertEquals(5L, event.getAssignedChildId());
        assertEquals(Set.of(3L), event.getLinkedCourseIds());
        assertSame(type, event.getEventType());
        assertNotNull(event.getStartAt());
        assertEquals(1, event.getCapacity());
    }

    @Test
    void rejectsInvalidMessagesWithoutWritingOrRequeuing() {
        for (String payload : new String[]{"invalid", "null", "{}", """
                {"assignmentId":10,"courseId":3,"childId":0}
                """}) {
            assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.receive(payload));
        }
        verifyNoInteractions(events, types);
    }
}
