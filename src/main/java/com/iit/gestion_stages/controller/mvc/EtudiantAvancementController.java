package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.AvancementDto;
import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.entity.enums.StatutEtape;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.EtapeService;
import com.iit.gestion_stages.service.StageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Espace étudiant : déclaration de l'avancement des étapes de son stage.
 * L'étudiant peut déclarer une étape « en cours » ou « terminée ». La validation
 * (statut VALIDEE) reste réservée à l'enseignant encadrant.
 * Chaque requête vérifie que le stage appartient à l'étudiant connecté.
 */
@Controller
@RequestMapping("/etudiant/stages/{stageId}/avancement")
public class EtudiantAvancementController {

    private static final String VUE = "etudiant/avancement";
    private static final String REDIRECT_STAGE = "redirect:/etudiant/stage";

    private final StageService stageService;
    private final EtapeService etapeService;

    public EtudiantAvancementController(StageService stageService, EtapeService etapeService) {
        this.stageService = stageService;
        this.etapeService = etapeService;
    }

    @GetMapping
    public String afficher(@PathVariable Long stageId,
                           @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                           Model model, RedirectAttributes ra) {
        try {
            StageDto stage = stageDeLEtudiant(stageId, utilisateur);
            List<EtapeDto> etapes = etapeService.listerParStage(stageId);

            long validees = etapes.stream().filter(EtapeDto::validee).count();
            long enAttente = etapes.stream()
                    .filter(e -> !e.validee() && e.statut() == StatutEtape.TERMINEE)
                    .count();

            model.addAttribute("stage", stage);
            model.addAttribute("etapes", etapes);
            model.addAttribute("nbValidees", validees);
            model.addAttribute("nbEnAttente", enAttente);
            model.addAttribute("pourcentageValidees", pourcentage(validees, etapes.size()));
            model.addAttribute("pourcentageEnAttente", pourcentage(enAttente, etapes.size()));
            return VUE;
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_STAGE;
        }
    }

    @PostMapping("/{etapeId}")
    public String declarer(@PathVariable Long stageId,
                           @PathVariable Long etapeId,
                           @RequestParam(required = false) StatutEtape statut,
                           @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                           RedirectAttributes ra) {
        // 1. Le stage doit appartenir à l'étudiant connecté
        try {
            stageDeLEtudiant(stageId, utilisateur);
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_STAGE;
        }

        // 2. L'étape doit appartenir à ce stage, et le statut demandé doit être autorisé
        try {
            boolean appartientAuStage = etapeService.listerParStage(stageId).stream()
                    .anyMatch(e -> e.id().equals(etapeId));
            if (!appartientAuStage) {
                throw new ResourceNotFoundException("Étape", etapeId);
            }
            if (statut != StatutEtape.EN_COURS && statut != StatutEtape.TERMINEE) {
                ra.addFlashAttribute("error",
                        "Statut invalide : vous pouvez seulement déclarer une étape « en cours » ou « terminée »");
                return redirectAvancement(stageId);
            }

            etapeService.declarerAvancement(etapeId, new AvancementDto(statut));
            ra.addFlashAttribute("success", statut == StatutEtape.TERMINEE
                    ? "Étape déclarée terminée : elle est en attente de validation par votre encadrant"
                    : "Étape déclarée en cours");
        } catch (BusinessException ex) {
            // ex : étape déjà validée par l'encadrant
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Étape introuvable");
        }
        return redirectAvancement(stageId);
    }

    /** Retourne le stage demandé uniquement s'il appartient à l'étudiant connecté. */
    private StageDto stageDeLEtudiant(Long stageId, UtilisateurPrincipal utilisateur) {
        return stageService.listerParEtudiant(utilisateur.id()).stream()
                .filter(s -> s.id().equals(stageId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
    }

    private int pourcentage(long partie, int total) {
        return total == 0 ? 0 : (int) (partie * 100 / total);
    }

    private String redirectAvancement(Long stageId) {
        return "redirect:/etudiant/stages/" + stageId + "/avancement";
    }
}