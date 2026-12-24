package com.example.communication_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record BoardRequest(
        @NotBlank String childId,
        @NotBlank String title,
        @Min(1) @Max(3) int level,
        List<String> pictogramIds) {
}
