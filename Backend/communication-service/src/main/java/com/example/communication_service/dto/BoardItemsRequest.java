package com.example.communication_service.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Nouvelle liste ordonnée des pictogrammes du tableau. */
public record BoardItemsRequest(@NotNull List<String> pictogramIds) {
}
