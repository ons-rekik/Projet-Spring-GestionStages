package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.controller.mvc.form.LivrableForm;
import com.iit.gestion_stages.dto.LivrableDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.LivrableService;
import com.iit.gestion_stages.service.StageService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Comparator;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;

/**
 * Espace étudiant : dépôt des informations ou liens vers les livrables de son stage.
 * Chaque requête vérifie que le stage appartient à l'étudiant connecté,
 * et que le livrable concerné appartient bien à ce stage.
 */
@Controller
@RequestMapping("/etudiant/stages/{stageId}/livrables")
public class EtudiantLivrableController {

    private static final String VUE = "etudiant/livrables";
    private static final String REDIRECT_STAGE = "redirect:/etudiant/stage";

    private final StageService stageService;
    private final LivrableService livrableService;

    public EtudiantLivrableController(StageService stageService, LivrableService livrableService) {
        this.stageService = stageService;
        this.livrableService = livrableService;
    }

    @GetMapping
    public String liste(@PathVariable Long stageId,
                        @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                        Model model, RedirectAttributes ra) {
        try {
            charger(stageDeLEtudiant(stageId, utilisateur), model);
            model.addAttribute("livrable", new LivrableForm());
            return VUE;
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_STAGE;
        }
    }

    @PostMapping
    public String deposer(@PathVariable Long stageId,
                          @Valid @ModelAttribute("livrable") LivrableForm form,
                          BindingResult result,
                          @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                          Model model, RedirectAttributes ra) {
        try {
            StageDto stage = stageDeLEtudiant(stageId, utilisateur);
            if (result.hasErrors()) {
                charger(stage, model);
                return VUE;
            }
            livrableService.deposer(stageId, form.toCreateDto());
            ra.addFlashAttribute("success", "Livrable déposé avec succès");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_STAGE;
        }
        return redirectLivrables(stageId);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long stageId,
                            @PathVariable Long id,
                            @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                            RedirectAttributes ra) {
        // 1. Le stage doit appartenir à l'étudiant connecté
        try {
            stageDeLEtudiant(stageId, utilisateur);
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT_STAGE;
        }

        // 2. Le livrable doit appartenir à ce stage
        try {
            boolean appartientAuStage = livrableService.listerParStage(stageId).stream()
                    .anyMatch(l -> l.id().equals(id));
            if (!appartientAuStage) {
                throw new ResourceNotFoundException("Livrable", id);
            }
            livrableService.supprimer(id);
            ra.addFlashAttribute("success", "Livrable supprimé");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Livrable introuvable");
        }
        return redirectLivrables(stageId);
    }

    /** Retourne le stage demandé uniquement s'il appartient à l'étudiant connecté. */
    private StageDto stageDeLEtudiant(Long stageId, UtilisateurPrincipal utilisateur) {
        return stageService.listerParEtudiant(utilisateur.id()).stream()
                .filter(s -> s.id().equals(stageId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
    }

    /** Charge le stage et ses livrables (les plus récents d'abord). */
    private void charger(StageDto stage, Model model) {
        List<LivrableDto> livrables = livrableService.listerParStage(stage.id()).stream()
                .sorted(Comparator.comparing(LivrableDto::id).reversed())
                .toList();
        model.addAttribute("stage", stage);
        model.addAttribute("livrables", livrables);
    }

    private String redirectLivrables(Long stageId) {
        return "redirect:/etudiant/stages/" + stageId + "/livrables";
    }

    @GetMapping("/{id}/fichier")
    public ResponseEntity<Resource> telecharger(@PathVariable Long stageId,
                                                @PathVariable Long id,
                                                @AuthenticationPrincipal UtilisateurPrincipal utilisateur) {
        try {
            stageDeLEtudiant(stageId, utilisateur);
            if (livrableService.listerParStage(stageId).stream().noneMatch(l -> l.id().equals(id))) {
                return ResponseEntity.notFound().build();
            }
            LivrableService.FichierLivrable fichier = livrableService.telecharger(id);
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
}