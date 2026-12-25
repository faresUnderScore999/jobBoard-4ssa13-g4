package com.example.cours_service.messaging;

import com.example.cours_service.client.GameClient;
import com.example.cours_service.domain.Competence;
import com.example.cours_service.repository.CompetenceRepository;
import com.example.cours_service.service.CompetenceProgressService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class GameSessionListenerTests {

    private final CompetenceRepository competences = mock(CompetenceRepository.class);
    private final EventPublisher publisher = mock(EventPublisher.class);
    private final GameClient games = mock(GameClient.class);
    private final GameSessionListener listener =
            new GameSessionListener(competences, new CompetenceProgressService(competences, publisher, games));

    private Competence competence(int mastery) {
        Competence c = new Competence();
        c.setId(1L);
        c.setChildId(7L);
        c.setName("communication");
        c.setMastery(mastery);
        when(competences.findByChildId(7L)).thenReturn(List.of(c));
        return c;
    }

    private static String session(String childId, int score) {
        return "{\"sessionId\":1,\"childId\":\"" + childId + "\",\"gameId\":3,\"category\":\"Communication\",\"score\":" + score + "}";
    }

    @Test
    void levelUpPublishesAndUnlocksOnlyMatchingInactiveGames() {
        Competence c = competence(48);
        when(games.games()).thenReturn(List.of(
                new GameClient.Game(3L, "ok", "communication", 2, false),
                new GameClient.Game(4L, "déjà actif", "communication", 1, true),
                new GameClient.Game(5L, "trop dur", "communication", 3, false),
                new GameClient.Game(6L, "autre", "motricité", 1, false)));

        listener.handle(session("7", 90));

        assertEquals(53, c.getMastery());
        verify(publisher).publishLevelChanged(c, 1, 2);
        verify(publisher).publishGameActivation(List.of(3L));
    }

    @Test
    void sameLevelPublishesNothing() {
        Competence c = competence(30);
        listener.handle(session("7", 50));
        assertEquals(31, c.getMastery());
        verifyNoInteractions(publisher, games);
    }

    @Test
    void gameServiceDownKeepsProgress() {
        Competence c = competence(48);
        when(games.games()).thenThrow(new RuntimeException("down"));
        listener.handle(session("7", 90));
        verify(competences).save(c);
        verify(publisher).publishLevelChanged(any(), anyInt(), anyInt());
    }

    @Test
    void uuidAndInvalidMessagesAreIgnored() {
        listener.handle(session("0f3c-uuid", 90));
        listener.handle("pas du json");
        verifyNoInteractions(competences, publisher, games);
    }
}
