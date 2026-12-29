package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.dto.SoutenanceCreateDto;
import com.iit.gestion_stages.dto.SoutenanceDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.EnseignantService;
import com.iit.gestion_stages.service.SoutenanceService;
import com.iit.gestion_stages.service.StageService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/soutenances")
public class AdminSoutenanceController {

    private static final String REDIRECT = "redirect:/admin/soutenances";

    private final SoutenanceService soutenanceService;
    private final StageService stageService;
    private final EnseignantService enseignantService;

    public AdminSoutenanceController(SoutenanceService soutenanceService,
                                     StageService stageService,
                                     EnseignantService enseignantService) {
        this.soutenanceService = soutenanceService;
        this.stageService = stageService;
        this.enseignantService = enseignantService;
    }

    @GetMapping
    public String liste(Model model) {
        List<StageDto> stages = stageService.lister();
        List<SoutenanceDto> soutenances = soutenanceService.lister();
        Set<Long> planifies = soutenances.stream()
                .map(SoutenanceDto::stageId).collect(Collectors.toSet());

        model.addAttribute("soutenances", soutenances);
        model.addAttribute("stages", stages.stream()
                .collect(Collectors.toMap(StageDto::id, Function.identity())));
        model.addAttribute("aPlanifier", stages.stream()
                .filter(s -> s.encadrantId() != null && !planifies.contains(s.id()))
                .filter(s -> s.statut() == StatutStage.EN_COURS || s.statut() == StatutStage.TERMINE)
                .toList());
        return "admin/soutenances/liste";
    }

    @GetMapping("/{stageId}")
    public String formulaire(@PathVariable Long stageId, Model model, RedirectAttributes ra) {
        try {
            SoutenanceDto s = soutenanceService.lister().stream()
                    .filter(x -> x.stageId().equals(stageId))
                    .findFirst().orElse(null);
            String date = s == null ? ""
                    : s.dateHeure().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
            return afficherFormulaire(stageId, model, date,
                    s == null ? 45 : s.dureeMinutes(),
                    s == null ? "" : s.salle(),
                    s == null ? null : s.presidentId(),
                    s == null ? null : s.rapporteurId());
        } catch (ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", "Stage introuvable");
            return REDIRECT;
        }
    }

    @PostMapping("/{stageId}")
    public String planifier(@PathVariable Long stageId,
                            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime dateHeure,
                            @RequestParam int duree,
                            @RequestParam String salle,
                            @RequestParam Long presidentId,
                            @RequestParam Long rapporteurId,
                            Model model, RedirectAttributes ra) {
        String erreur;
        if (duree < 15 || duree > 240) {
            erreur = "La durée doit être comprise entre 15 et 240 minutes";
        } else if (salle.isBlank()) {
            erreur = "La salle est obligatoire";
        } else {
            try {
                soutenanceService.planifier(stageId,
                        new SoutenanceCreateDto(dateHeure, duree, salle, presidentId, rapporteurId));
                ra.addFlashAttribute("success", "Soutenance enregistrée");
                return REDIRECT;
            } catch (BusinessException ex) {
                erreur = ex.getMessage();
            } catch (ResourceNotFoundException ex) {
                erreur = "Stage ou enseignant introuvable";
            }
        }
        // On réaffiche le formulaire avec la saisie.
        model.addAttribute("error", erreur);
        return afficherFormulaire(stageId, model, dateHeure.toString(), duree, salle, presidentId, rapporteurId);
    }

    @PostMapping("/{stageId}/annuler")
    public String annuler(@PathVariable Long stageId, RedirectAttributes ra) {
        try {
            soutenanceService.annuler(stageId);
            ra.addFlashAttribute("success", "Soutenance annulée");
        } catch (BusinessException | ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return REDIRECT;
    }

    @PostMapping("/{stageId}/soutenu")
    public String soutenu(@PathVariable Long stageId, RedirectAttributes ra) {
        try {
            stageService.marquerSoutenu(stageId);
            ra.addFlashAttribute("success", "Stage marqué comme soutenu");
        } catch (BusinessException | ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return REDIRECT;
    }

    private String afficherFormulaire(Long stageId, Model model, String date, int duree,
                                      String salle, Long presidentId, Long rapporteurId) {
        model.addAttribute("stage", stageService.obtenir(stageId));
        model.addAttribute("enseignants", enseignantService.lister());
        model.addAttribute("dateHeure", date);
        model.addAttribute("duree", duree);
        model.addAttribute("salle", salle);
        model.addAttribute("presidentId", presidentId);
        model.addAttribute("rapporteurId", rapporteurId);
        return "admin/soutenances/form";
    }
}