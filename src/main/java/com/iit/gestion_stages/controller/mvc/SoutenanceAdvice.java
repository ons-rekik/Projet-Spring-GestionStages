package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.SoutenanceDto;
import com.iit.gestion_stages.service.SoutenanceService;
import com.iit.gestion_stages.service.StageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.HashMap;
import java.util.Map;

/** Ajoute les soutenances de l'étudiant à la page « Mon stage ». */
@ControllerAdvice(assignableTypes = EtudiantController.class)
public class SoutenanceAdvice {

    private final SoutenanceService soutenanceService;
    private final StageService stageService;

    public SoutenanceAdvice(SoutenanceService soutenanceService, StageService stageService) {
        this.soutenanceService = soutenanceService;
        this.stageService = stageService;
    }

    @ModelAttribute("soutenances")
    public Map<Long, SoutenanceDto> soutenances(@AuthenticationPrincipal UtilisateurPrincipal u) {
        Map<Long, SoutenanceDto> resultat = new HashMap<>();
        if (u != null) {
            var mesStages = stageService.listerParEtudiant(u.id()).stream().map(s -> s.id()).toList();
            soutenanceService.lister().stream()
                    .filter(s -> mesStages.contains(s.stageId()))
                    .forEach(s -> resultat.put(s.stageId(), s));
        }
        return resultat;
    }
}