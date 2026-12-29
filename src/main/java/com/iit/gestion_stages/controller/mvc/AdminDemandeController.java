package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.dto.DemandeEncadrementDto;
import com.iit.gestion_stages.dto.ProposerEncadrantsDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.DemandeEncadrementService;
import com.iit.gestion_stages.service.EnseignantService;
import com.iit.gestion_stages.service.StageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Espace administrateur : proposer des encadrants à un stage, dans un ordre précis. */
@Controller
@RequestMapping("/admin/affectations/{stageId}/demandes")
public class AdminDemandeController {

    private final DemandeEncadrementService demandeService;
    private final StageService stageService;
    private final EnseignantService enseignantService;

    public AdminDemandeController(DemandeEncadrementService demandeService,
                                  StageService stageService,
                                  EnseignantService enseignantService) {
        this.demandeService = demandeService;
        this.stageService = stageService;
        this.enseignantService = enseignantService;
    }

    @GetMapping
    public String afficher(@PathVariable Long stageId, Model model, RedirectAttributes ra) {
        try {
            StageDto stage = stageService.obtenir(stageId);
            List<DemandeEncadrementDto> demandes = demandeService.listerParStage(stageId);

            boolean enCours = demandes.stream().anyMatch(d ->
                    d.statut() == StatutDemande.EN_ATTENTE || d.statut() == StatutDemande.EN_FILE);

            model.addAttribute("stage", stage);
            model.addAttribute("demandes", demandes);
            model.addAttribute("enseignants", enseignantService.lister());
            model.addAttribute("dejaRefuses", refuses(demandes));
            model.addAttribute("enCours", enCours);
            model.addAttribute("peutProposer", !enCours
                    && stage.encadrantId() == null
                    && stage.statut() == StatutStage.EN_ATTENTE);
            return "admin/affectations/demandes";
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return "redirect:/admin/affectations";
        }
    }

    @PostMapping
    public String proposer(@PathVariable Long stageId,
                           @RequestParam(required = false) List<Long> enseignantIds,
                           @RequestParam(defaultValue = "false") boolean inclureRefuses,
                           RedirectAttributes ra) {
        // Les listes laissées vides sont ignorées ; l'ordre est celui de la page.
        List<Long> ids = enseignantIds == null
                ? List.of()
                : enseignantIds.stream().filter(Objects::nonNull).toList();

        try {
            boolean aucunRefus = refuses(demandeService.listerParStage(stageId)).isEmpty();
            if (ids.isEmpty() || (ids.size() == 1 && aucunRefus)) {
                ra.addFlashAttribute("error", "Choisissez au moins 2 enseignants");
            } else {
                demandeService.proposer(stageId, new ProposerEncadrantsDto(ids, inclureRefuses));
                ra.addFlashAttribute("success", "Demande envoyée au premier enseignant");
            }
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage ou enseignant introuvable");
        }
        return "redirect:/admin/affectations/" + stageId + "/demandes";
    }

    private Set<Long> refuses(List<DemandeEncadrementDto> demandes) {
        return demandes.stream()
                .filter(d -> d.statut() == StatutDemande.REFUSEE)
                .map(DemandeEncadrementDto::enseignantId)
                .collect(Collectors.toSet());
    }
}