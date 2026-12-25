package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/** Exports CSV : réservés à l'administration (règle dans SecurityConfig). */
@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
public class ExportRestController {

    private final ExportService exportService;

    @GetMapping("/etudiants.csv")
    public ResponseEntity<byte[]> etudiants() {
        return csv("etudiants.csv", exportService.etudiants());
    }

    @GetMapping("/stages.csv")
    public ResponseEntity<byte[]> stages() {
        return csv("stages.csv", exportService.stages());
    }

    @GetMapping("/soutenances.csv")
    public ResponseEntity<byte[]> soutenances() {
        return csv("soutenances.csv", exportService.soutenances());
    }

    static ResponseEntity<byte[]> csv(String nom, String contenu) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nom + "\"")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .body(contenu.getBytes(StandardCharsets.UTF_8));
    }
}
