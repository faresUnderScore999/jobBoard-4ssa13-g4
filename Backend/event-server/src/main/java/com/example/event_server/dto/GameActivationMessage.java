package com.example.event_server.dto;

import java.util.List;

public record GameActivationMessage(Long eventId, List<Long> gameIds) {
}