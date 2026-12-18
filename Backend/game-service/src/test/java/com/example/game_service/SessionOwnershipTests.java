package com.example.game_service;

import com.example.game_service.config.GamePlayedProducer;
import com.example.game_service.model.Game;
import com.example.game_service.model.Session;
import com.example.game_service.repository.GameRepository;
import com.example.game_service.repository.SessionRepository;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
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

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class SessionOwnershipTests {
    private static final String BASE = "/games/sessions";
    @MockitoBean JwtDecoder decoder;
    @MockitoBean GamePlayedProducer producer;
    @Autowired SessionRepository sessions;
    @Autowired GameRepository games;
    MockMvc mvc;
    Long gameId;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context, @Autowired FilterChainProxy security) {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        identity("alice", "child");
        identity("bob", "parent");
        identity("staff", "specialist");
        identity("outsider", "unknown");
        gameId = games.save(new Game(null, "Puzzle", "Logic", 1)).getId();
    }

    void identity(String subject, String role) {
        when(decoder.decode(subject)).thenReturn(Jwt.withTokenValue(subject).header("alg", "RS256")
                .subject(subject).claim("resource_access", Map.of("gateway", Map.of("roles", List.of(role))))
                .build());
    }

    Long createMine() throws Exception {
        mvc.perform(post(BASE + "/me").header("Authorization", "Bearer alice")
                .contentType("application/json").content("{\"gameId\":" + gameId + ",\"score\":20}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.childId").value("alice"))
                .andExpect(jsonPath("$.playedAt").isNotEmpty()).andExpect(jsonPath("$.score").value(20));
        verify(producer).publishGamePlayed(any(Session.class));
        return sessions.findByGameId(gameId).getFirst().getId();
    }

    @Test
    void ownerCanRecordViewFilterAndDelete() throws Exception {
        Long id = createMine();
        mvc.perform(get(BASE + "/me?gameId=" + gameId).header("Authorization", "Bearer alice"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].childId").value("alice"));
        mvc.perform(get(BASE + "/me?gameId=-1").header("Authorization", "Bearer alice"))
                .andExpect(status().isOk()).andExpect(content().string("[]"));
        mvc.perform(get(BASE + "/" + id).header("Authorization", "Bearer alice")).andExpect(status().isOk());
        mvc.perform(delete(BASE + "/me/" + id).header("Authorization", "Bearer alice"))
                .andExpect(status().isNoContent());
        assertFalse(sessions.existsById(id));
    }

    @Test
    void usersCannotReadOrDeleteAnotherPlayersSession() throws Exception {
        Long id = createMine();
        mvc.perform(get(BASE + "/me?childId=alice").header("Authorization", "Bearer bob"))
                .andExpect(status().isOk()).andExpect(content().string("[]"));
        mvc.perform(get(BASE + "/" + id).header("Authorization", "Bearer bob")).andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/me/" + id).header("Authorization", "Bearer bob"))
                .andExpect(status().isNotFound());
        assertTrue(sessions.existsById(id));
        mvc.perform(get(BASE + "/" + id).header("Authorization", "Bearer staff")).andExpect(status().isOk());
    }

    @Test
    void restrictsManagementAndGameDeletion() throws Exception {
        mvc.perform(get(BASE + "/me")).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/me").header("Authorization", "Bearer outsider")).andExpect(status().isForbidden());
        for (String path : List.of(BASE, "/games/games/" + gameId + "/sessions")) {
            mvc.perform(get(path).header("Authorization", "Bearer bob")).andExpect(status().isForbidden());
            mvc.perform(get(path).header("Authorization", "Bearer staff")).andExpect(status().isOk());
        }
        mvc.perform(delete("/games/games/" + gameId).header("Authorization", "Bearer bob"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/games/games/" + gameId)).andExpect(status().isOk());
        mvc.perform(put(BASE + "/1").header("Authorization", "Bearer bob")).andExpect(status().isForbidden());
    }

    @Test
    void rejectsSpoofedOwnerAndInvalidScores() throws Exception {
        for (String field : List.of("\"childId\":\"bob\"", "\"rewardId\":5", "\"playedAt\":\"2030-01-01\"")) {
            mvc.perform(post(BASE + "/me").header("Authorization", "Bearer alice").contentType("application/json")
                    .content("{\"gameId\":" + gameId + ",\"score\":20," + field + "}")).andExpect(status().isBadRequest());
        }
        mvc.perform(post(BASE + "/me").header("Authorization", "Bearer alice").contentType("application/json")
                .content("{\"gameId\":" + gameId + ",\"score\":-1}")).andExpect(status().isBadRequest());
        assertTrue(sessions.findByGameId(gameId).isEmpty());
    }
}
