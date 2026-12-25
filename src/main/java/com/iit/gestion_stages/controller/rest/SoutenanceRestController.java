package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.SoutenanceCreateDto;
import com.iit.gestion_stages.dto.SoutenanceDto;
import com.iit.gestion_stages.service.RappelSoutenanceService;
import com.iit.gestion_stages.service.SoutenanceService;
import jakarta.validation.Valid;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.AccesService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SoutenanceRestController {

    private final AccesService acces;
    private final SoutenanceService soutenanceService;
    private final RappelSoutenanceService rappelService;

    @GetMapping("/soutenances")
    public List<SoutenanceDto> lister(Authentication auth) {
        AccesService.Acteur acteur = acces.acteur(auth);
        List<SoutenanceDto> toutes = soutenanceService.lister();
        if (acteur.estAdmin()) {
            return toutes;
        }
        // Enseignant : les soutenances où il est encadrant, président ou rapporteur. Étudiant : la sienne.
        return toutes.stream().filter(so -> acteur.role() == Role.ENSEIGNANT
                ? acteur.id().equals(so.encadrantId()) || acteur.id().equals(so.presidentId())
                        || acteur.id().equals(so.rapporteurId())
                : acces.estStageDe(so.stageId(), acteur)).toList();
    }

    @GetMapping("/stages/{stageId}/soutenance")
    public SoutenanceDto obtenir(@PathVariable Long stageId, Authentication auth) {
        acces.verifierSoutenance(stageId, auth);
        return soutenanceService.obtenirParStage(stageId);
    }

    /** Crée ou modifie la soutenance du stage. */
    @PutMapping("/stages/{stageId}/soutenance")
    public SoutenanceDto planifier(@PathVariable Long stageId, @Valid @RequestBody SoutenanceCreateDto dto) {
        return soutenanceService.planifier(stageId, dto);
    }

    @DeleteMapping("/stages/{stageId}/soutenance")
    public ResponseEntity<Void> annuler(@PathVariable Long stageId) {
        soutenanceService.annuler(stageId);
        return ResponseEntity.noContent().build();
    }

    /** Déclenche les rappels J-7 / J-1 à la demande (utile pour tester sans attendre 8h00). */
    @PostMapping("/soutenances/rappels")
    public Map<String, Integer> envoyerRappels() {
        return Map.of("envoyees", rappelService.envoyerRappels());
    }
}
