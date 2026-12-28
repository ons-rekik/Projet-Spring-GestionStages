package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EvaluationCreateDto(
        @NotNull(message = "La note est obligatoire")
        @DecimalMin(value = "0", message = "La note doit être comprise entre 0 et 20")
        @DecimalMax(value = "20", message = "La note doit être comprise entre 0 et 20")
        Double note,
        @Size(max = 1000, message = "L'appréciation ne doit pas dépasser 1000 caractères")
        String appreciation
) {}
