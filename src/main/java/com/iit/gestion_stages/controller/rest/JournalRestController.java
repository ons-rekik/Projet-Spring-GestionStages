package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.ActionJournalDto;
import com.iit.gestion_stages.dto.HistoriqueDto;
import com.iit.gestion_stages.dto.PageDto;
import com.iit.gestion_stages.service.HistoriqueService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Journal d'activité : réservé à l'administration (règle dans SecurityConfig). */
@RestController
@RequestMapping("/api/journal")
@RequiredArgsConstructor
public class JournalRestController {

    private final HistoriqueService historiqueService;

    @GetMapping
    public PageDto<HistoriqueDto> lister(@RequestParam(required = false) String action,
                                         @RequestParam(required = false) Long stageId,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int taille) {
        return historiqueService.rechercher(action, stageId, du, au, page, taille);
    }

    @GetMapping("/actions")
    public List<ActionJournalDto> actions() {
        return historiqueService.actions();
    }
}
