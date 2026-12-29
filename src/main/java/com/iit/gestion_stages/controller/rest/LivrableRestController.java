package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.dto.LivrableCreateDto;
import com.iit.gestion_stages.dto.LivrableDto;
import com.iit.gestion_stages.service.EtapeService;
import com.iit.gestion_stages.service.LivrableEtapeService;
import com.iit.gestion_stages.service.LivrableService;
import com.iit.gestion_stages.service.LivrableService.FichierLivrable;
import jakarta.validation.Valid;
import com.iit.gestion_stages.service.AccesService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.security.core.Authentication;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LivrableRestController {

    private final AccesService acces;
    private final LivrableService livrableService;
    private final LivrableEtapeService livrableEtapeService;
    private final EtapeService etapeService;

    @GetMapping("/stages/{stageId}/livrables")
    public List<LivrableDto> listerParStage(@PathVariable Long stageId, Authentication auth) {
        acces.verifierStage(stageId, auth);
        return livrableService.listerParStage(stageId);
    }

    @PostMapping(value = "/stages/{stageId}/livrables", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LivrableDto> deposer(@PathVariable Long stageId,
                                               @Valid @RequestBody LivrableCreateDto dto, Authentication auth) {
        acces.verifierStage(stageId, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(livrableService.deposer(stageId, dto));
    }

    /** Dépôt d'un fichier (formulaire multipart : champs « titre » et « fichier »). */
    @PostMapping(value = "/stages/{stageId}/livrables", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LivrableDto> deposerFichier(@PathVariable Long stageId,
                                                      @RequestParam("titre") String titre,
                                                      @RequestParam("fichier") MultipartFile fichier, Authentication auth) {
        acces.verifierStage(stageId, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(livrableService.deposerFichier(stageId, titre, fichier));
    }

    /**
     * L'étudiant termine une tâche en joignant son livrable (champ « lien » ou « fichier », pas les deux ;
     * « titre » facultatif). Le livrable est rattaché à l'étape, qui passe à « Terminée ».
     */
    @PostMapping(value = "/stages/{stageId}/etapes/{etapeId}/terminer", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EtapeDto terminerEtape(@PathVariable Long stageId, @PathVariable Long etapeId,
                                  @RequestParam(value = "titre", required = false) String titre,
                                  @RequestParam(value = "lien", required = false) String lien,
                                  @RequestParam(value = "fichier", required = false) MultipartFile fichier,
                                  Authentication auth) {
        acces.verifierStage(stageId, auth);
        livrableEtapeService.terminer(stageId, etapeId, titre, lien, fichier);
        return etapeService.listerParStage(stageId).stream()
                .filter(e -> e.id().equals(etapeId)).findFirst().orElseThrow();
    }

    /** Livrables d'une étape, les plus récents d'abord. */
    @GetMapping("/etapes/{etapeId}/livrables")
    public List<LivrableDto> listerParEtape(@PathVariable Long etapeId, Authentication auth) {
        acces.verifierEtape(etapeId, auth);
        return livrableEtapeService.listerParEtape(etapeId);
    }

    @GetMapping("/livrables/{id}/fichier")
    public ResponseEntity<Resource> telecharger(@PathVariable Long id, Authentication auth) {
        acces.verifierLivrable(id, auth);
        FichierLivrable fichier = livrableService.telecharger(id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(fichier.nom(), StandardCharsets.UTF_8).build();
        ResponseEntity.BodyBuilder reponse = ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM);
        if (fichier.taille() != null) {
            reponse.contentLength(fichier.taille());
        }
        return reponse.body(fichier.ressource());
    }

    @DeleteMapping("/livrables/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, Authentication auth) {
        acces.verifierLivrable(id, auth);
        livrableService.supprimer(id);
    }
}
