package com.example.communication_service.dto;

import com.example.communication_service.model.RequestStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdate(@NotNull RequestStatus status) {
}
