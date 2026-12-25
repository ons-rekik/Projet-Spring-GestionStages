package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.AvancementDto;
import com.iit.gestion_stages.dto.CorrectionDto;
import com.iit.gestion_stages.dto.EtapeCreateDto;
import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.service.EtapeService;
import jakarta.validation.Valid;
import com.iit.gestion_stages.service.AccesService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EtapeRestController {

    private final AccesService acces;
    private final EtapeService etapeService;

    @GetMapping("/stages/{stageId}/etapes")
    public List<EtapeDto> listerParStage(@PathVariable Long stageId, Authentication auth) {
        acces.verifierStage(stageId, auth);
        return etapeService.listerParStage(stageId);
    }

    @PostMapping("/stages/{stageId}/etapes")
    public ResponseEntity<EtapeDto> creer(@PathVariable Long stageId,
                                          @Valid @RequestBody EtapeCreateDto dto, Authentication auth) {
        acces.verifierStage(stageId, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(etapeService.creer(stageId, dto));
    }

    @PutMapping("/etapes/{id}/avancement")
    public EtapeDto declarerAvancement(@PathVariable Long id, @Valid @RequestBody AvancementDto dto, Authentication auth) {
        acces.verifierEtape(id, auth);
        return etapeService.declarerAvancement(id, dto);
    }

    @PutMapping("/etapes/{id}/validation")
    public EtapeDto valider(@PathVariable Long id, Authentication auth) {
        acces.verifierEtape(id, auth);
        return etapeService.valider(id);
    }

    /** L'encadrant renvoie une étape terminée en correction, avec un message. */
    @PutMapping("/etapes/{id}/correction")
    public EtapeDto demanderCorrection(@PathVariable Long id, @Valid @RequestBody CorrectionDto dto, Authentication auth) {
        acces.verifierEtape(id, auth);
        return etapeService.demanderCorrection(id, dto);
    }

    @DeleteMapping("/etapes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, Authentication auth) {
        acces.verifierEtape(id, auth);
        etapeService.supprimer(id);
    }
}
