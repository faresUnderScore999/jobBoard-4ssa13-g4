package com.example.event_server.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

public record EventDto(Long id, String title, LocalDateTime startAt, String location, int capacity, Long eventTypeId, List<Long> linkedGameIds, boolean hasActivityPack) implements Serializable {
}