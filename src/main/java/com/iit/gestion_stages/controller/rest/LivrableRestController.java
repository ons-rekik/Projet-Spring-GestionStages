package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.LivrableCreateDto;
import com.iit.gestion_stages.dto.LivrableDto;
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
