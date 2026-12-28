package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.EvenementDto;
import com.iit.gestion_stages.service.CalendrierService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/calendrier")
public class CalendrierController {

    private final CalendrierService calendrierService;

    public CalendrierController(CalendrierService calendrierService) {
        this.calendrierService = calendrierService;
    }

    @GetMapping
    public String afficher(@RequestParam(required = false) String mois,
                           @AuthenticationPrincipal UtilisateurPrincipal u, Model model) {
        YearMonth m = lireMois(mois);
        List<EvenementDto> evenements = evenements(u, m);
        Map<LocalDate, List<EvenementDto>> parJour = evenements.stream()
                .collect(Collectors.groupingBy(e -> e.dateHeure().toLocalDate()));

        // Semaines complètes, du lundi au dimanche.
        List<List<LocalDate>> semaines = new ArrayList<>();
        LocalDate jour = m.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        while (!jour.isAfter(m.atEndOfMonth())) {
            List<LocalDate> semaine = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                semaine.add(jour);
                jour = jour.plusDays(1);
            }
            semaines.add(semaine);
        }

        model.addAttribute("evenements", evenements);
        model.addAttribute("parJour", parJour);
        model.addAttribute("semaines", semaines);
        model.addAttribute("numeroMois", m.getMonthValue());
        model.addAttribute("titreMois",
                m.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)));
        model.addAttribute("mois", m.toString());
        model.addAttribute("precedent", m.minusMonths(1).toString());
        model.addAttribute("suivant", m.plusMonths(1).toString());
        return "calendrier";
    }

    @GetMapping("/export.ics")
    public ResponseEntity<byte[]> exporter(@RequestParam(required = false) String mois,
                                           @AuthenticationPrincipal UtilisateurPrincipal u) {
        String ics = calendrierService.exporterIcs(evenements(u, lireMois(mois)));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"calendrier-stages.ics\"")
                .contentType(MediaType.parseMediaType("text/calendar;charset=UTF-8"))
                .body(ics.getBytes(StandardCharsets.UTF_8));
    }

    private List<EvenementDto> evenements(UtilisateurPrincipal u, YearMonth m) {
        return calendrierService.evenements(u.role(), u.id(),
                m.atDay(1).atStartOfDay(), m.atEndOfMonth().atTime(23, 59, 59));
    }

    private YearMonth lireMois(String mois) {
        if (mois == null) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(mois);
        } catch (DateTimeParseException ex) {
            return YearMonth.now();
        }
    }
}