package com.example.communication_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Demande de l'enfant : les pictogrammes qu'il a touchés, dans l'ordre. */
public record ChildRequestCreate(
        @NotBlank String childId,
        @NotEmpty List<String> pictogramIds) {
}
