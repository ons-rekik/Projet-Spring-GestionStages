package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.EvenementDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.CalendrierService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/** Le calendrier est toujours celui de la personne connectée (identité lue dans le jeton). */
@RestController
@RequestMapping("/api/calendrier")
@RequiredArgsConstructor
public class CalendrierRestController {

    private final CalendrierService calendrierService;

    @GetMapping
    public List<EvenementDto> evenements(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return calendrierService.evenements(role(jwt), Long.valueOf(jwt.getSubject()), debut, fin);
    }

    @GetMapping("/export.ics")
    public ResponseEntity<byte[]> exporter(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        List<EvenementDto> evenements = calendrierService.evenements(role(jwt), Long.valueOf(jwt.getSubject()), debut, fin);
        byte[] contenu = calendrierService.exporterIcs(evenements).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"calendrier-stages.ics\"")
                .header(HttpHeaders.CONTENT_TYPE, "text/calendar; charset=UTF-8")
                .body(contenu);
    }

    private Role role(Jwt jwt) {
        return Role.valueOf(jwt.getClaimAsString("role"));
    }
}
