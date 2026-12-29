package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.service.ImportEtudiantsService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/admin/etudiants/import")
public class AdminImportController {

    private static final String VUE = "admin/etudiants/import";
    private static final long TAILLE_MAX = 1024 * 1024;

    private final ImportEtudiantsService importService;

    public AdminImportController(ImportEtudiantsService importService) {
        this.importService = importService;
    }

    @GetMapping
    public String formulaire() {
        return VUE;
    }

    @PostMapping
    public String importer(@RequestParam("fichier") MultipartFile fichier, Model model) throws IOException {
        if (fichier.isEmpty()) {
            model.addAttribute("error", "Choisissez un fichier CSV non vide");
        } else if (fichier.getSize() > TAILLE_MAX) {
            model.addAttribute("error", "Fichier trop volumineux : 1 Mo maximum");
        } else {
            try {
                String contenu = ImportEtudiantsService.lireTexte(fichier.getBytes());
                model.addAttribute("resultat", importService.importer(contenu));
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        // Pas de redirection : les mots de passe temporaires ne s'affichent qu'une fois.
        return VUE;
    }

    @GetMapping("/modele.csv")
    public ResponseEntity<byte[]> modele() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"modele-import-etudiants.csv\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(ImportEtudiantsService.modele().getBytes(StandardCharsets.UTF_8));
    }
}