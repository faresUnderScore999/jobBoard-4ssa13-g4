package com.example.game_service.dto;

import java.util.List;

public record GameActivationRequest(Long eventId, List<Long> gameIds) {
}