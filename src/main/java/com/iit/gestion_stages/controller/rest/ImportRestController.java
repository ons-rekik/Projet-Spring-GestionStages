package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.ImportResultatDto;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.service.ImportEtudiantsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Import d'étudiants par fichier CSV : réservé à l'administration (règle dans SecurityConfig). */
@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
public class ImportRestController {

    private static final long TAILLE_MAX = 1024 * 1024;

    private final ImportEtudiantsService importService;

    @PostMapping(value = "/etudiants", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResultatDto etudiants(@RequestParam("fichier") MultipartFile fichier) throws IOException {
        if (fichier.isEmpty()) {
            throw new BusinessException("Le fichier est vide");
        }
        if (fichier.getSize() > TAILLE_MAX) {
            throw new BusinessException("Fichier trop volumineux : 1 Mo maximum pour un import");
        }
        return importService.importer(ImportEtudiantsService.lireTexte(fichier.getBytes()));
    }

    @GetMapping("/etudiants/modele.csv")
    public ResponseEntity<byte[]> modele() {
        return ExportRestController.csv("modele-import-etudiants.csv", ImportEtudiantsService.modele());
    }
}
