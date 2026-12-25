package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record SoutenanceCreateDto(
        @NotNull(message = "La date et l'heure sont obligatoires") LocalDateTime dateHeure,
        @Min(value = 15, message = "La durée minimale est de 15 minutes")
        @Max(value = 240, message = "La durée maximale est de 240 minutes")
        Integer dureeMinutes,
        @NotBlank(message = "La salle est obligatoire") String salle,
        @NotNull(message = "Le président du jury est obligatoire") Long presidentId,
        @NotNull(message = "Le rapporteur est obligatoire") Long rapporteurId
) {}
