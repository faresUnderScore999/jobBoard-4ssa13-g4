package com.example.communication_service.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.communication_service.messaging.CommunicationEvents.BoardAdaptedEvent;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MessagingRulesTest {

    @Test
    void mostUsedPictogramsMoveFirstAndTiesKeepOrder() {
        List<String> reordered = RequestAnalyticsListener.reorderByUsage(
                List.of("manger", "boire", "jouer", "dormir"),
                Map.of("manger", 1L, "boire", 5L, "jouer", 1L));
        assertThat(reordered).containsExactly("boire", "manger", "jouer", "dormir");
    }

    @Test
    void escalationStartsAtThreeOpenUrgentRequests() {
        assertThat(UrgentAlertListener.shouldEscalate(2)).isFalse();
        assertThat(UrgentAlertListener.shouldEscalate(3)).isTrue();
    }

    @Test
    void notificationMessageDependsOnDirection() {
        assertThat(BoardAdaptedListener.message(new BoardAdaptedEvent("b", "7", 1, 2, 65, 0, null)))
                .startsWith("Bravo");
        assertThat(BoardAdaptedListener.message(new BoardAdaptedEvent("b", "7", 3, 1, 30, 4, "langage")))
                .contains("simplifié").contains("langage");
    }
}
