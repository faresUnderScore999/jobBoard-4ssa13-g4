package com.example.game_service;

import com.example.game_service.client.EventClient;
import com.example.game_service.model.Game;
import com.example.game_service.model.GameDeactivation;
import com.example.game_service.repository.*;
import com.example.game_service.service.GameService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameEventTests {
    @Mock GameRepository games;
    @Mock LevelRepository levels;
    @Mock SessionRepository sessions;
    @Mock GameDeactivationRepository outbox;
    @Mock EventClient events;
    @InjectMocks GameService service;

    private Game activeGame() {
        Game game = new Game(1L, "Memory", "Puzzle", 1);
        game.setActive(true);
        when(games.findById(1L)).thenReturn(Optional.of(game));
        return game;
    }

    @Test
    void refusesDeletionBeforeRemovingAnyData() {
        activeGame();
        when(events.checkLinks(1L)).thenReturn(new EventClient.LinkStatus(1L, true),
                new EventClient.LinkStatus(1L, null), null);
        for (int status : new int[]{409, 503, 503}) {
            var error = assertThrows(ResponseStatusException.class, () -> service.delete(1L));
            assertEquals(status, error.getStatusCode().value());
        }
        verifyNoInteractions(levels, sessions);
        verify(games, never()).deleteById(anyLong());
    }

    @Test
    void allowsDeletionWhenUnlinked() {
        activeGame();
        when(events.checkLinks(1L)).thenReturn(new EventClient.LinkStatus(1L, false));
        service.delete(1L);
        verify(games).deleteById(1L);
    }

    @Test
    void onlyAnExplicitActiveToInactiveTransitionQueuesCleanup() {
        Game game = activeGame();
        service.update(1L, new GameService.Update("Updated", null, null, null));
        assertTrue(game.isActive());
        verifyNoInteractions(outbox);
        var deactivate = new GameService.Update(null, null, null, false);
        service.update(1L, deactivate);
        service.update(1L, deactivate);
        assertFalse(game.isActive());
        assertEquals("Updated", game.getTitle());
        verify(outbox).save(any(GameDeactivation.class));
    }
}
