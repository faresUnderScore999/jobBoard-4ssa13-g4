package com.example.event_server;

import com.example.event_server.entity.Event;
import com.example.event_server.entity.EventType;
import com.example.event_server.repository.EventRepository;
import com.example.event_server.repository.EventTypeRepository;
import com.example.event_server.repository.RegistrationRepository;
import com.example.event_server.repository.ScheduleChangeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class RegistrationOwnershipTests {
    private static final String BASE = "/events/registrations";
    @MockitoBean JwtDecoder decoder;
    @Autowired RegistrationRepository registrations;
    @Autowired ScheduleChangeRepository outbox;
    @Autowired EventRepository events;
    @Autowired EventTypeRepository types;
    MockMvc mvc;
    Long eventId;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context, @Autowired FilterChainProxy security) {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        identity("alice", "child");
        identity("bob", "parent");
        identity("staff", "specialist");
        identity("outsider", "unknown");
        EventType type = new EventType();
        type.setName("Workshop");
        Event event = new Event();
        event.setEventType(types.save(type));
        event.setStartAt(LocalDateTime.now().plusDays(2));
        event.setLocation("Studio");
        event.setTitle("Painting");
        event.setCapacity(1);
        eventId = events.save(event).getId();
    }

    void identity(String subject, String role) {
        when(decoder.decode(subject)).thenReturn(Jwt.withTokenValue(subject).header("alg", "RS256")
                .subject(subject).claim("resource_access", Map.of("gateway", Map.of("roles", List.of(role))))
                .build());
    }

    Long createMine() throws Exception {
        mvc.perform(post(BASE + "/me").header("Authorization", "Bearer alice")
                .contentType("application/json").content("{\"eventId\":" + eventId + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value("alice"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        return registrations.findByEventId(eventId).getFirst().getId();
    }

    @Test
    void selfRegistrationAndCancellationNotifyTheSchedule() throws Exception {
        long before = outbox.count();
        Long id = createMine();
        mvc.perform(get(BASE + "/me").header("Authorization", "Bearer alice"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].userId").value("alice"));
        mvc.perform(get(BASE + "/" + id).header("Authorization", "Bearer alice")).andExpect(status().isOk());
        mvc.perform(delete(BASE + "/me/" + id).header("Authorization", "Bearer alice"))
                .andExpect(status().isNoContent());
        assertEquals("CANCELLED", registrations.findById(id).orElseThrow().getStatus());
        assertEquals(before + 2, outbox.count());
    }

    @Test
    void usersCannotReadOrCancelAnotherOwnersRegistration() throws Exception {
        Long id = createMine();
        mvc.perform(get(BASE + "/me?userId=alice").header("Authorization", "Bearer bob"))
                .andExpect(status().isOk()).andExpect(content().string("[]"));
        mvc.perform(get(BASE + "/" + id).header("Authorization", "Bearer bob")).andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/me/" + id).header("Authorization", "Bearer bob"))
                .andExpect(status().isNotFound());
        assertEquals("PENDING", registrations.findById(id).orElseThrow().getStatus());
        mvc.perform(get(BASE + "/" + id).header("Authorization", "Bearer staff")).andExpect(status().isOk());
    }

    @Test
    void rejectsImpersonationAndProtectsAllRosterRoutes() throws Exception {
        mvc.perform(get(BASE + "/me")).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/me").header("Authorization", "Bearer outsider")).andExpect(status().isForbidden());
        for (String path : List.of(BASE, BASE + "/events/" + eventId, "/events/events/" + eventId + "/registrations")) {
            mvc.perform(get(path).header("Authorization", "Bearer bob")).andExpect(status().isForbidden());
            mvc.perform(get(path).header("Authorization", "Bearer staff")).andExpect(status().isOk());
        }
        mvc.perform(post(BASE + "/me").header("Authorization", "Bearer bob").contentType("application/json")
                .content("{\"eventId\":" + eventId + ",\"userId\":\"alice\",\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isBadRequest());
        assertTrue(registrations.findByEventId(eventId).isEmpty());
    }

    @Test
    void rejectsDuplicateAndOverCapacityRequests() throws Exception {
        createMine();
        for (String token : List.of("alice", "bob")) {
            mvc.perform(post(BASE + "/me").header("Authorization", "Bearer " + token)
                    .contentType("application/json").content("{\"eventId\":" + eventId + "}"))
                    .andExpect(status().isConflict());
        }
    }
}
