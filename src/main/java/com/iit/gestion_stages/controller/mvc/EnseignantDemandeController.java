package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.DemandeEncadrementDto;
import com.iit.gestion_stages.dto.ReponseDemandeDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.DemandeEncadrementService;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Espace enseignant : accepter ou refuser les demandes d'encadrement. */
@Controller
@RequestMapping("/enseignant/demandes")
public class EnseignantDemandeController {

    private static final String REDIRECT = "redirect:/enseignant/demandes";

    private final DemandeEncadrementService demandeService;
    private final StageService stageService;

    public EnseignantDemandeController(DemandeEncadrementService demandeService,
                                       StageService stageService) {
        this.demandeService = demandeService;
        this.stageService = stageService;
    }

    @GetMapping
    public String liste(@AuthenticationPrincipal UtilisateurPrincipal utilisateur, Model model) {
        List<DemandeEncadrementDto> demandes =
                demandeService.listerEnAttentePourEnseignant(utilisateur.id());

        Map<Long, StageDto> stages = new HashMap<>();
        for (DemandeEncadrementDto d : demandes) {
            stages.put(d.stageId(), stageService.obtenir(d.stageId()));
        }

        model.addAttribute("demandes", demandes);
        model.addAttribute("stages", stages);
        return "enseignant/demandes";
    }

    @PostMapping("/{id}/accepter")
    public String accepter(@PathVariable Long id,
                           @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                           RedirectAttributes ra) {
        try {
            // L'identifiant vient de la session : on ne répond que pour soi.
            demandeService.accepter(id, new ReponseDemandeDto(utilisateur.id(), null));
            ra.addFlashAttribute("success", "Demande acceptée : vous encadrez ce stage");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Demande introuvable");
        }
        return REDIRECT;
    }

    @PostMapping("/{id}/refuser")
    public String refuser(@PathVariable Long id,
                          @RequestParam(defaultValue = "") String motif,
                          @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                          RedirectAttributes ra) {
        if (motif.length() > 500) {
            ra.addFlashAttribute("error", "Le motif ne doit pas dépasser 500 caractères");
            return REDIRECT;
        }
        try {
            demandeService.refuser(id, new ReponseDemandeDto(utilisateur.id(), motif));
            ra.addFlashAttribute("success", "Demande refusée");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Demande introuvable");
        }
        return REDIRECT;
    }
}