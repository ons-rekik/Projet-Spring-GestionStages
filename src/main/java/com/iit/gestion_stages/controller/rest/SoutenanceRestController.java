package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.SoutenanceCreateDto;
import com.iit.gestion_stages.dto.SoutenanceDto;
import com.iit.gestion_stages.service.RappelSoutenanceService;
import com.iit.gestion_stages.service.SoutenanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SoutenanceRestController {

    private final SoutenanceService soutenanceService;
    private final RappelSoutenanceService rappelService;

    @GetMapping("/soutenances")
    public List<SoutenanceDto> lister() {
        return soutenanceService.lister();
    }

    @GetMapping("/stages/{stageId}/soutenance")
    public SoutenanceDto obtenir(@PathVariable Long stageId) {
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
