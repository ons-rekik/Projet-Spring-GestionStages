package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.AffectationDto;
import com.iit.gestion_stages.dto.PageDto;
import com.iit.gestion_stages.dto.StageCreateDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.dto.StatutStageDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.service.StageService;
import jakarta.validation.Valid;
import com.iit.gestion_stages.service.AccesService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stages")
@RequiredArgsConstructor
public class StageRestController {

    private final AccesService acces;
    private final StageService stageService;

    @GetMapping
    public List<StageDto> lister(@RequestParam(required = false) StatutStage statut,
                                 @RequestParam(required = false) Long etudiantId,
                                 @RequestParam(required = false) Long encadrantId,
                                 @RequestParam(required = false, defaultValue = "false") boolean sansEncadrant,
                                 Authentication auth) {
        AccesService.Acteur acteur = acces.acteur(auth);
        if (!acteur.estAdmin()) {
            // Un étudiant ne reçoit que son stage, un enseignant que ses stagiaires, quels que soient les paramètres.
            List<StageDto> miens = acteur.role() == Role.ETUDIANT
                    ? stageService.listerParEtudiant(acteur.id())
                    : stageService.listerParEncadrant(acteur.id());
            return statut == null ? miens : miens.stream().filter(s -> s.statut() == statut).toList();
        }
        if (statut != null) {
            return stageService.listerParStatut(statut);
        }
        if (etudiantId != null) {
            return stageService.listerParEtudiant(etudiantId);
        }
        if (encadrantId != null) {
            return stageService.listerParEncadrant(encadrantId);
        }
        if (sansEncadrant) {
            return stageService.listerSansEncadrant();
        }
        return stageService.lister();
    }

    /** Recherche paginée : chacun ne cherche que parmi les stages qu'il a le droit de voir. */
    @GetMapping("/recherche")
    public PageDto<StageDto> rechercher(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) StatutStage statut,
                                        @RequestParam(required = false) Long encadrantId,
                                        @RequestParam(required = false, defaultValue = "false") boolean sansEncadrant,
                                        @RequestParam(required = false) String annee,
                                        @RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "10") int taille,
                                        Authentication auth) {
        AccesService.Acteur acteur = acces.acteur(auth);
        Long etudiant = acteur.role() == Role.ETUDIANT ? acteur.id() : null;
        Long encadrant = acteur.role() == Role.ENSEIGNANT ? acteur.id() : null;
        return stageService.rechercher(etudiant, encadrant, q, statut, encadrantId, sansEncadrant, annee, page, taille);
    }

    @GetMapping("/{id}")
    public StageDto obtenir(@PathVariable Long id, Authentication auth) {
        acces.verifierStage(id, auth);
        return stageService.obtenir(id);
    }

    @PostMapping
    public ResponseEntity<StageDto> creer(@Valid @RequestBody StageCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stageService.creer(dto));
    }

    @PutMapping("/{id}")
    public StageDto modifier(@PathVariable Long id, @Valid @RequestBody StageCreateDto dto) {
        return stageService.modifier(id, dto);
    }

    @PutMapping("/{id}/encadrant")
    public StageDto affecterEncadrant(@PathVariable Long id, @Valid @RequestBody AffectationDto dto) {
        return stageService.affecterEncadrant(id, dto);
    }

    @PutMapping("/{id}/statut")
    public StageDto changerStatut(@PathVariable Long id, @Valid @RequestBody StatutStageDto dto) {
        return stageService.changerStatut(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        stageService.supprimer(id);
    }

    /** L'encadrant signale que le stage est prêt pour la soutenance (notifie l'administration). */
    @PutMapping("/{id}/pret-soutenance")
    public StageDto declarerPretSoutenance(@PathVariable Long id, Authentication auth) {
        acces.verifierStage(id, auth);
        return stageService.declarerPretSoutenance(id);
    }

    /** Signale que le stage a été soutenu (administration uniquement, après la date de soutenance). */
    @PutMapping("/{id}/soutenu")
    public StageDto marquerSoutenu(@PathVariable Long id, Authentication auth) {
        acces.verifierAdmin(auth);
        return stageService.marquerSoutenu(id);
    }
}
