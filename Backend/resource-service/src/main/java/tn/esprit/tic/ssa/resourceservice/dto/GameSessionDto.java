package tn.esprit.tic.ssa.resourceservice.dto;

import java.time.LocalDateTime;

public record GameSessionDto(
        Long id,
        String childId,
        int score,
        LocalDateTime playedAt,
        Long gameId,
        Long rewardId
) {
}