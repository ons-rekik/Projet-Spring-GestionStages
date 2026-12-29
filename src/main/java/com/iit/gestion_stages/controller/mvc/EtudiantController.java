package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.EnseignantDto;
import com.iit.gestion_stages.dto.EntrepriseDto;
import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.EnseignantService;
import com.iit.gestion_stages.service.EntrepriseService;
import com.iit.gestion_stages.service.EtapeService;
import com.iit.gestion_stages.service.StageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * Espace étudiant : consultation des informations de son stage.
 * L'étudiant est celui qui est connecté (session) : aucun identifiant n'est passé dans l'URL,
 * un étudiant ne peut donc consulter que ses propres stages.
 */
@Controller
@RequestMapping("/etudiant")
public class EtudiantController {

    private static final String VUE_STAGE = "etudiant/mon-stage";

    private final StageService stageService;
    private final EntrepriseService entrepriseService;
    private final EnseignantService enseignantService;
    private final EtapeService etapeService;

    public EtudiantController(StageService stageService,
                              EntrepriseService entrepriseService,
                              EnseignantService enseignantService,
                              EtapeService etapeService) {
        this.stageService = stageService;
        this.entrepriseService = entrepriseService;
        this.enseignantService = enseignantService;
        this.etapeService = etapeService;
    }

    /**
     * Données d'un stage préparées pour la vue : le stage, son entreprise,
     * son encadrant (null s'il n'est pas encore affecté) et la progression des étapes.
     */
    public record StageVue(StageDto stage,
                           EntrepriseDto entreprise,
                           EnseignantDto encadrant,
                           int nbEtapes,
                           long nbValidees,
                           int pourcentage) {
    }

    @GetMapping("/stage")
    public String monStage(@AuthenticationPrincipal UtilisateurPrincipal utilisateur, Model model) {
        try {
            List<StageVue> stages = stageService.listerParEtudiant(utilisateur.id()).stream()
                    .map(this::versVue)
                    .toList();
            model.addAttribute("stages", stages);
        } catch (ResourceNotFoundException ex) {
            // donnée liée supprimée entre-temps : on affiche la page vide avec un message
            model.addAttribute("stages", List.<StageVue>of());
            model.addAttribute("error", "Impossible de charger les informations de votre stage");
        }
        return VUE_STAGE;
    }

    private StageVue versVue(StageDto stage) {
        EntrepriseDto entreprise = entrepriseService.obtenir(stage.entrepriseId());
        EnseignantDto encadrant = (stage.encadrantId() != null)
                ? enseignantService.obtenir(stage.encadrantId())
                : null;

        List<EtapeDto> etapes = etapeService.listerParStage(stage.id());
        long validees = etapes.stream().filter(EtapeDto::validee).count();
        int pourcentage = etapes.isEmpty() ? 0 : (int) (validees * 100 / etapes.size());

        return new StageVue(stage, entreprise, encadrant, etapes.size(), validees, pourcentage);
    }
}