package com.iit.gestion_stages.dto;

import java.time.LocalDate;

public record EvaluationDto(Long id, Long stageId, Double note, String appreciation, LocalDate dateEvaluation) {}
