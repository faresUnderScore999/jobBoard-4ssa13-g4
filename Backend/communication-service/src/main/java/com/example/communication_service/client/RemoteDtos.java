package com.example.communication_service.client;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Vues minimales des objets renvoyés par les autres microservices.
 * Seuls les champs utiles sont déclarés : les champs inconnus sont ignorés à la désérialisation.
 */
public final class RemoteDtos {

    private RemoteDtos() {
    }

    /** resource-service : GET /api/resources/{id} */
    public record ResourceDto(String id, String title, String description, String type, String level,
                              int ageMin, int ageMax, List<ResourceFileDto> files) {
    }

    public record ResourceFileDto(String fileName, String url, String type) {
    }

    /** cours-service : GET /cours/competences/by-child */
    public record CompetenceDto(Long id, Long childId, String name, int mastery) {
    }

    /** consultation-service : GET /consultations/appointments?childId= */
    public record AppointmentDto(String id, String childId, LocalDateTime startAt, LocalDateTime endAt,
                                 String mode, String status, String reason, SpecialistDto specialist) {
    }

    public record SpecialistDto(String id, String firstName, String lastName, String specialty) {
    }

    /** game-service : GET /games/sessions */
    public record GameSessionDto(Long id, String childId, int score, LocalDateTime playedAt, Long gameId, Long rewardId) {
    }

    /** event-server : GET /events/registrations */
    public record RegistrationDto(Long id, Long eventId, String userId, String status) {
    }

    /** event-server : GET /events/events/{id} */
    public record EventDto(Long id, String title, LocalDateTime startAt, String location, int capacity, Long eventTypeId) {
    }
}
