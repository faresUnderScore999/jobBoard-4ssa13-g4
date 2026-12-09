package com.example.communication_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.communication_service.exception.BusinessException;
import com.example.communication_service.model.Board;
import com.example.communication_service.model.Pictogram;
import com.example.communication_service.model.PictogramCategory;
import com.example.communication_service.model.RequestPriority;
import com.example.communication_service.model.RequestStatus;
import com.example.communication_service.repository.BoardRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommunicationRulesTest {

    static Pictogram picto(String id, String label, PictogramCategory category, int level) {
        Pictogram p = new Pictogram();
        p.setId(id);
        p.setLabel(label);
        p.setCategory(category);
        p.setLevel(level);
        return p;
    }

    @Test
    void sentenceIsBuiltFromLabelsInOrder() {
        String sentence = ChildRequestService.buildSentence(List.of(
                picto("1", "je veux", PictogramCategory.ACTION, 1),
                picto("2", "boire", PictogramCategory.BESOIN, 1)));
        assertThat(sentence).isEqualTo("Je veux boire");
    }

    @Test
    void requestWithUrgencyPictogramIsUrgent() {
        assertThat(ChildRequestService.priorityOf(List.of(
                picto("1", "j'ai mal", PictogramCategory.URGENCE, 1)))).isEqualTo(RequestPriority.URGENT);
        assertThat(ChildRequestService.priorityOf(List.of(
                picto("2", "jouer", PictogramCategory.ACTIVITE, 1)))).isEqualTo(RequestPriority.NORMAL);
    }

    @Test
    void statusOnlyMovesForwardOneStep() {
        assertThat(RequestStatus.SENT.canMoveTo(RequestStatus.ACKNOWLEDGED)).isTrue();
        assertThat(RequestStatus.SENT.canMoveTo(RequestStatus.RESOLVED)).isFalse();
        assertThat(RequestStatus.RESOLVED.canMoveTo(RequestStatus.SENT)).isFalse();
    }

    @Test
    void boardRejectsTooComplexPictogramAndDuplicates() {
        PictogramService pictos = mock(PictogramService.class);
        when(pictos.findAllInOrder(anyList()))
                .thenReturn(List.of(picto("a", "émotions mixtes", PictogramCategory.EMOTION, 3)));
        BoardService service = new BoardService(mock(BoardRepository.class), pictos);

        assertThatThrownBy(() -> service.validateItems(1, List.of("a")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("trop complexe");
        assertThatThrownBy(() -> service.validateItems(3, List.of("a", "a")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("qu'une fois");
    }

    @Test
    void boardSizeDependsOnLevel() {
        assertThat(Board.maxItemsForLevel(1)).isEqualTo(8);
        assertThat(Board.maxItemsForLevel(2)).isEqualTo(16);
        assertThat(Board.maxItemsForLevel(3)).isEqualTo(32);
    }
}
