package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.SoutenanceService;
import com.iit.gestion_stages.service.StageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;

@Controller
@RequestMapping("/enseignant/soutenances")
public class EnseignantSoutenanceController {

    private final SoutenanceService soutenanceService;
    private final StageService stageService;

    public EnseignantSoutenanceController(SoutenanceService soutenanceService, StageService stageService) {
        this.soutenanceService = soutenanceService;
        this.stageService = stageService;
    }

    @GetMapping
    public String liste(@AuthenticationPrincipal UtilisateurPrincipal u, Model model) {
        model.addAttribute("moi", u.id());
        model.addAttribute("enCours", stageService.listerParEncadrant(u.id()).stream()
                .filter(s -> s.statut() == StatutStage.EN_COURS)
                .toList());
        model.addAttribute("soutenances", soutenanceService.lister().stream()
                .filter(s -> Objects.equals(s.encadrantId(), u.id())
                        || Objects.equals(s.presidentId(), u.id())
                        || Objects.equals(s.rapporteurId(), u.id()))
                .toList());
        return "enseignant/soutenances";
    }

    @PostMapping("/{stageId}/pret")
    public String pret(@PathVariable Long stageId,
                       @AuthenticationPrincipal UtilisateurPrincipal u,
                       RedirectAttributes ra) {
        try {
            if (!Objects.equals(stageService.obtenir(stageId).encadrantId(), u.id())) {
                throw new BusinessException("Vous n'êtes pas l'encadrant de ce stage");
            }
            stageService.declarerPretSoutenance(stageId);
            ra.addFlashAttribute("success", "Stage déclaré prêt : l'administration est prévenue");
        } catch (BusinessException | ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/enseignant/soutenances";
    }
}