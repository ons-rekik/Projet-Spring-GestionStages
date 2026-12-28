package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.EvaluationCreateDto;
import com.iit.gestion_stages.dto.EvaluationDto;
import com.iit.gestion_stages.service.AccesService;
import com.iit.gestion_stages.service.EvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Évaluation d'un stage : lecture par les acteurs du stage, saisie réservée à l'administration (SecurityConfig). */
@RestController
@RequestMapping("/api/stages/{stageId}/evaluation")
@RequiredArgsConstructor
public class EvaluationRestController {

    private final AccesService acces;
    private final EvaluationService evaluationService;

    @GetMapping
    public EvaluationDto obtenir(@PathVariable Long stageId, Authentication auth) {
        acces.verifierStage(stageId, auth);
        return evaluationService.obtenir(stageId);
    }

    @PutMapping
    public EvaluationDto enregistrer(@PathVariable Long stageId, @Valid @RequestBody EvaluationCreateDto dto) {
        return evaluationService.enregistrer(stageId, dto);
    }
}
