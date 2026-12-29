package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.DemandeEncadrementDto;
import com.iit.gestion_stages.dto.ProposerEncadrantsDto;
import com.iit.gestion_stages.dto.ReponseDemandeDto;
import com.iit.gestion_stages.service.DemandeEncadrementService;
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
public class DemandeEncadrementRestController {

    private final AccesService acces;
    private final DemandeEncadrementService demandeService;

    /** Historique des demandes d'un stage (tous les tours). */
    @GetMapping("/stages/{stageId}/demandes-encadrement")
    public List<DemandeEncadrementDto> listerParStage(@PathVariable Long stageId, Authentication auth) {
        acces.verifierAdmin(auth);
        return demandeService.listerParStage(stageId);
    }

    /** L'admin propose au moins 2 enseignants, dans l'ordre de sollicitation. */
    @PostMapping("/stages/{stageId}/demandes-encadrement")
    public ResponseEntity<List<DemandeEncadrementDto>> proposer(@PathVariable Long stageId,
                                                                @Valid @RequestBody ProposerEncadrantsDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(demandeService.proposer(stageId, dto));
    }

    /** « Mes demandes » : les demandes en attente de réponse d'un enseignant. */
    @GetMapping("/demandes-encadrement")
    public List<DemandeEncadrementDto> mesDemandes(@RequestParam Long enseignantId, Authentication auth) {
        acces.verifierEnseignant(enseignantId, auth);
        return demandeService.listerEnAttentePourEnseignant(enseignantId);
    }

    @PutMapping("/demandes-encadrement/{id}/accepter")
    public DemandeEncadrementDto accepter(@PathVariable Long id, @Valid @RequestBody ReponseDemandeDto dto, Authentication auth) {
        acces.verifierDemande(id, auth);
        acces.verifierEnseignant(dto.enseignantId(), auth);
        return demandeService.accepter(id, dto);
    }

    @PutMapping("/demandes-encadrement/{id}/refuser")
    public DemandeEncadrementDto refuser(@PathVariable Long id, @Valid @RequestBody ReponseDemandeDto dto, Authentication auth) {
        acces.verifierDemande(id, auth);
        acces.verifierEnseignant(dto.enseignantId(), auth);
        return demandeService.refuser(id, dto);
    }
}
