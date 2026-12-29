package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.controller.mvc.form.EtapeForm;
import com.iit.gestion_stages.dto.CorrectionDto;
import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.dto.LivrableDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.EtapeService;
import com.iit.gestion_stages.service.LivrableEtapeService;
import com.iit.gestion_stages.service.LivrableService;
import com.iit.gestion_stages.service.StageService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Controller
@RequestMapping("/enseignant/stages/{stageId}/etapes")
public class EnseignantEtapeController {

    private static final String VUE = "enseignant/etapes";
    private static final String REDIRECT_ETUDIANTS = "redirect:/enseignant/etudiants";

    private final StageService stageService;
    private final EtapeService etapeService;
    private final LivrableService livrableService;
    private final LivrableEtapeService livrableEtapeService;

    public EnseignantEtapeController(StageService stageService, EtapeService etapeService,
                                     LivrableService livrableService,
                                     LivrableEtapeService livrableEtapeService) {
        this.stageService = stageService;
        this.etapeService = etapeService;
        this.livrableService = livrableService;
        this.livrableEtapeService = livrableEtapeService;
    }

    @GetMapping
    public String liste(@PathVariable Long stageId,
                        @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                        Model model, RedirectAttributes ra) {
        try {
            charger(stageId, utilisateur, model);
            model.addAttribute("etape", new EtapeForm());
            return VUE;
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
        }
        return REDIRECT_ETUDIANTS;
    }

    @PostMapping
    public String ajouter(@PathVariable Long stageId,
                          @Valid @ModelAttribute("etape") EtapeForm form,
                          BindingResult result,
                          @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                          Model model, RedirectAttributes ra) {
        try {
            stageDeLEncadrant(stageId, utilisateur);
            if (result.hasErrors()) {
                charger(stageId, utilisateur, model);
                return VUE;
            }
            etapeService.creer(stageId, form.toCreateDto());
            ra.addFlashAttribute("success", "Étape ajoutée avec succès");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return REDIRECT_ETUDIANTS;
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_ETUDIANTS;
        }
        return redirectEtapes(stageId);
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long stageId, @PathVariable Long id,
                          @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                          RedirectAttributes ra) {
        try {
            stageDeLEncadrant(stageId, utilisateur);
            verifierEtapeDuStage(stageId, id);
            etapeService.valider(id);
            ra.addFlashAttribute("success", "Étape validée");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Étape introuvable");
        }
        return redirectEtapes(stageId);
    }

    @PostMapping("/{id}/correction")
    public String corriger(@PathVariable Long stageId, @PathVariable Long id,
                           @RequestParam(defaultValue = "") String commentaire,
                           @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                           RedirectAttributes ra) {
        try {
            stageDeLEncadrant(stageId, utilisateur);
            verifierEtapeDuStage(stageId, id);
            if (commentaire.isBlank() || commentaire.length() > 1500) {
                ra.addFlashAttribute("error", "Écrivez ce qu'il faut corriger (1500 caractères maximum)");
            } else {
                etapeService.demanderCorrection(id, new CorrectionDto(commentaire));
                ra.addFlashAttribute("success", "Tâche mise en correction");
            }
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Étape introuvable");
        }
        return redirectEtapes(stageId);
    }

    @GetMapping("/livrables/{livrableId}/fichier")
    public ResponseEntity<Resource> telecharger(@PathVariable Long stageId,
                                                @PathVariable Long livrableId,
                                                @AuthenticationPrincipal UtilisateurPrincipal utilisateur) {
        try {
            stageDeLEncadrant(stageId, utilisateur);
            if (livrableService.listerParStage(stageId).stream().noneMatch(l -> l.id().equals(livrableId))) {
                return ResponseEntity.notFound().build();
            }
            LivrableService.FichierLivrable fichier = livrableService.telecharger(livrableId);
            String disposition = ContentDisposition.attachment()
                    .filename(fichier.nom(), StandardCharsets.UTF_8).build().toString();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                    .header("X-Content-Type-Options", "nosniff")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(fichier.ressource());
        } catch (ResourceNotFoundException | BusinessException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    private void charger(Long stageId, UtilisateurPrincipal utilisateur, Model model) {
        StageDto stage = stageDeLEncadrant(stageId, utilisateur);
        List<EtapeDto> etapes = etapeService.listerParStage(stageId);
        long validees = etapes.stream().filter(EtapeDto::validee).count();
        int pourcentage = etapes.isEmpty() ? 0 : (int) (validees * 100 / etapes.size());

        Map<Long, List<LivrableDto>> livrables = new HashMap<>();
        for (EtapeDto e : etapes) {
            livrables.put(e.id(), livrableEtapeService.listerParEtape(e.id()));
        }

        model.addAttribute("stage", stage);
        model.addAttribute("etapes", etapes);
        model.addAttribute("livrables", livrables);
        model.addAttribute("nbValidees", validees);
        model.addAttribute("pourcentage", pourcentage);
    }

    private StageDto stageDeLEncadrant(Long stageId, UtilisateurPrincipal utilisateur) {
        StageDto stage = stageService.obtenir(stageId);
        if (!Objects.equals(stage.encadrantId(), utilisateur.id())) {
            throw new BusinessException("Vous n'êtes pas l'encadrant de ce stage");
        }
        return stage;
    }

    private void verifierEtapeDuStage(Long stageId, Long id) {
        if (etapeService.listerParStage(stageId).stream().noneMatch(e -> e.id().equals(id))) {
            throw new ResourceNotFoundException("Étape", id);
        }
    }

    private String redirectEtapes(Long stageId) {
        return "redirect:/enseignant/stages/" + stageId + "/etapes";
    }
}