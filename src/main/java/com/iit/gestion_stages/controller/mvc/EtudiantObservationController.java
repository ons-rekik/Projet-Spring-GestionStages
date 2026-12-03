package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.ObservationDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.ObservationService;
import com.iit.gestion_stages.service.StageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;

/**
 * Espace étudiant : consultation (lecture seule) des observations de son encadrant.
 * Le stage demandé doit appartenir à l'étudiant connecté.
 */
@Controller
@RequestMapping("/etudiant/stages/{stageId}/observations")
public class EtudiantObservationController {

    private static final String VUE = "etudiant/observations";
    private static final String REDIRECT_STAGE = "redirect:/etudiant/stage";

    private final StageService stageService;
    private final ObservationService observationService;

    public EtudiantObservationController(StageService stageService,
                                         ObservationService observationService) {
        this.stageService = stageService;
        this.observationService = observationService;
    }

    @GetMapping
    public String liste(@PathVariable Long stageId,
                        @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                        Model model, RedirectAttributes ra) {
        try {
            StageDto stage = stageDeLEtudiant(stageId, utilisateur);

            // les plus récentes d'abord
            List<ObservationDto> observations = observationService.listerParStage(stageId).stream()
                    .sorted(Comparator.comparing(ObservationDto::id).reversed())
                    .toList();

            model.addAttribute("stage", stage);
            model.addAttribute("observations", observations);
            return VUE;
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_STAGE;
        }
    }

    /** Retourne le stage demandé uniquement s'il appartient à l'étudiant connecté. */
    private StageDto stageDeLEtudiant(Long stageId, UtilisateurPrincipal utilisateur) {
        return stageService.listerParEtudiant(utilisateur.id()).stream()
                .filter(s -> s.id().equals(stageId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
    }
}