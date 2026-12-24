package com.example.communication_service.dto;

import com.example.communication_service.model.PictogramCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PictogramRequest(
        @NotBlank String label,
        @NotNull PictogramCategory category,
        String imageUrl,
        @Min(1) @Max(3) int level) {
}
