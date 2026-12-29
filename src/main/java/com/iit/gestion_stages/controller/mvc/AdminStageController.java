package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.controller.mvc.form.StageForm;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.dto.StatistiquesDto;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.EntrepriseService;
import com.iit.gestion_stages.service.EtudiantService;
import com.iit.gestion_stages.service.StageService;
import com.iit.gestion_stages.service.StatistiquesService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Espace administrateur : gestion des stages (création, modification, suppression)
 * et consultation des statistiques.
 * C'est l'administrateur qui ajoute les stages ; l'encadrant est affecté à part
 * (page /admin/affectations).
 */
@Controller
@RequestMapping("/admin/stages")
public class AdminStageController {

    private static final String VUE_LISTE = "admin/stages/liste";
    private static final String VUE_FORM = "admin/stages/form";
    private static final String REDIRECT_LISTE = "redirect:/admin/stages";

    private final StageService stageService;
    private final StatistiquesService statistiquesService;
    private final EtudiantService etudiantService;
    private final EntrepriseService entrepriseService;

    public AdminStageController(StageService stageService,
                                StatistiquesService statistiquesService,
                                EtudiantService etudiantService,
                                EntrepriseService entrepriseService) {
        this.stageService = stageService;
        this.statistiquesService = statistiquesService;
        this.etudiantService = etudiantService;
        this.entrepriseService = entrepriseService;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) StatutStage statut,
                        @RequestParam(required = false) String q,
                        Model model) {
        List<StageDto> stages = (statut != null)
                ? stageService.listerParStatut(statut)
                : stageService.lister();

        if (q != null && !q.isBlank()) {
            String recherche = q.trim().toLowerCase();
            stages = stages.stream()
                    .filter(s -> contient(s.sujet(), recherche)
                            || contient(s.etudiantNomComplet(), recherche)
                            || contient(s.entrepriseNom(), recherche)
                            || contient(s.encadrantNomComplet(), recherche))
                    .toList();
        }

        StatistiquesDto stats = statistiquesService.obtenir();
        model.addAttribute("stages", stages);
        model.addAttribute("stats", stats);
        model.addAttribute("stagesParStatut", stats.stagesParStatut());
        model.addAttribute("statuts", StatutStage.values());
        model.addAttribute("statut", statut);
        model.addAttribute("q", q);
        return VUE_LISTE;
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("stage", new StageForm());
        return formulaire(model);
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("stage", StageForm.from(stageService.obtenir(id)));
            return formulaire(model);
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_LISTE;
        }
    }

    @PostMapping
    public String enregistrer(@Valid @ModelAttribute("stage") StageForm form,
                              BindingResult result, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return formulaire(model);
        }
        try {
            if (form.getId() == null) {
                stageService.creer(form.toCreateDto());
                ra.addFlashAttribute("success",
                        "Stage créé avec succès. Pensez à lui affecter un encadrant (menu Affectations).");
            } else {
                stageService.modifier(form.getId(), form.toCreateDto());
                ra.addFlashAttribute("success", "Stage modifié avec succès");
            }
        } catch (BusinessException ex) {
            // ex. date de fin antérieure à la date de début : on reste sur le formulaire
            String champ = ex.getMessage().startsWith("Cet étudiant") ? "etudiantId" : "dateFin";
            result.rejectValue(champ, "stage.invalide", ex.getMessage());
            return formulaire(model);
        } catch (ResourceNotFoundException ex) {
            // stage, étudiant ou entreprise supprimé entre-temps
            ra.addFlashAttribute("error", "Stage, étudiant ou entreprise introuvable");
        }
        return REDIRECT_LISTE;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        try {
            stageService.supprimer(id);
            ra.addFlashAttribute("success", "Stage supprimé");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
        }
        return REDIRECT_LISTE;
    }

    /**
     * Prépare les listes déroulantes (étudiants, entreprises) puis renvoie la vue du formulaire.
     * Appelée à chaque affichage du formulaire, y compris après une erreur de validation,
     * car dans ce cas on réaffiche la page sans redirection.
     */
    private String formulaire(Model model) {
        model.addAttribute("etudiants", etudiantService.lister());
        model.addAttribute("entreprises", entrepriseService.lister());
        return VUE_FORM;
    }

    private boolean contient(String valeur, String recherche) {
        return valeur != null && valeur.toLowerCase().contains(recherche);
    }
}