package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.EvenementDto;
import com.iit.gestion_stages.entity.Reunion;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.ReunionRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Calendrier de la personne connectée.
 * Étudiant : ses réunions et sa soutenance. Enseignant : les réunions des stages qu'il encadre et les
 * soutenances où il siège (encadrant, président, rapporteur). Administrateur : toutes les soutenances.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CalendrierService {

    private static final DateTimeFormatter ICS = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final StageRepository stageRepository;
    private final ReunionRepository reunionRepository;
    private final SoutenanceRepository soutenanceRepository;

    public List<EvenementDto> evenements(Role role, Long utilisateurId, LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new BusinessException("La période demandée est invalide");
        }
        List<EvenementDto> resultat = new ArrayList<>();

        if (role == Role.ADMIN) {
            soutenanceRepository.findByDateHeureBetween(debut, fin)
                    .forEach(s -> resultat.add(versEvenement(s, true)));
        } else {
            List<Stage> stages = role == Role.ETUDIANT
                    ? stageRepository.findByEtudiantId(utilisateurId)
                    : stageRepository.findByEncadrantId(utilisateurId);
            for (Stage stage : stages) {
                for (Reunion r : reunionRepository.findByStageIdOrderByDateDesc(stage.getId())) {
                    if (dansLaPeriode(r.getDate(), debut, fin)) {
                        resultat.add(versEvenement(r));
                    }
                }
                Soutenance s = soutenanceRepository.findByStageId(stage.getId()).orElse(null);
                if (s != null && dansLaPeriode(s.getDateHeure(), debut, fin)) {
                    resultat.add(versEvenement(s, false));
                }
            }
            if (role == Role.ENSEIGNANT) {
                // Soutenances où il est président ou rapporteur (sans être l'encadrant, déjà couvert plus haut).
                for (Soutenance s : soutenanceRepository.findByDateHeureBetween(debut, fin)) {
                    boolean president = s.getPresident() != null && s.getPresident().getId().equals(utilisateurId);
                    boolean rapporteur = s.getRapporteur() != null && s.getRapporteur().getId().equals(utilisateurId);
                    boolean dejaPresent = resultat.stream()
                            .anyMatch(e -> EvenementDto.SOUTENANCE.equals(e.type()) && e.stageId().equals(s.getStage().getId()));
                    if ((president || rapporteur) && !dejaPresent) {
                        resultat.add(versEvenement(s, false));
                    }
                }
            }
        }
        resultat.sort(Comparator.comparing(EvenementDto::dateHeure));
        return resultat;
    }

    /** Fichier iCalendar (.ics) lisible par Google Agenda, Outlook, Apple Calendrier. */
    public String exporterIcs(List<EvenementDto> evenements) {
        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//IIT//Gestion des stages//FR\r\nCALSCALE:GREGORIAN\r\n");
        String maintenant = LocalDateTime.now(ZoneOffset.UTC).format(ICS) + "Z";
        int numero = 0;
        for (EvenementDto e : evenements) {
            numero++;
            ics.append("BEGIN:VEVENT\r\n");
            ics.append("UID:").append(e.type().toLowerCase()).append('-').append(e.stageId()).append('-')
                    .append(e.dateHeure().format(ICS)).append('-').append(numero).append("@iit-stages\r\n");
            ics.append("DTSTAMP:").append(maintenant).append("\r\n");
            ics.append("DTSTART:").append(e.dateHeure().format(ICS)).append("\r\n");
            ics.append("DTEND:").append(e.dateHeure().plusMinutes(e.dureeMinutes()).format(ICS)).append("\r\n");
            ics.append("SUMMARY:").append(echapper(e.titre())).append("\r\n");
            if (e.lieu() != null && !e.lieu().isBlank()) {
                ics.append("LOCATION:").append(echapper(e.lieu())).append("\r\n");
            }
            if (e.detail() != null && !e.detail().isBlank()) {
                ics.append("DESCRIPTION:").append(echapper(e.detail())).append("\r\n");
            }
            ics.append("END:VEVENT\r\n");
        }
        ics.append("END:VCALENDAR\r\n");
        return ics.toString();
    }

    private boolean dansLaPeriode(LocalDateTime date, LocalDateTime debut, LocalDateTime fin) {
        return date != null && !date.isBefore(debut) && !date.isAfter(fin);
    }

    private EvenementDto versEvenement(Reunion r) {
        Stage stage = r.getStage();
        String avec = stage.getEncadrant() == null ? "" : "Encadrant : " + stage.getEncadrant().getPrenom()
                + " " + stage.getEncadrant().getNom() + ". ";
        String titre = "Réunion de suivi · " + stage.getEtudiant().getPrenom() + " " + stage.getEtudiant().getNom();
        return new EvenementDto(EvenementDto.REUNION, titre,
                r.getDate().format(HEURE) + " · " + avec.trim(), r.getDate(), 60, r.getLieu(), stage.getId());
    }

    private EvenementDto versEvenement(Soutenance s, boolean admin) {
        Stage stage = s.getStage();
        String etudiant = stage.getEtudiant().getPrenom() + " " + stage.getEtudiant().getNom();
        String jury = "Jury : " + nom(stage.getEncadrant()) + ", " + nom(s.getPresident()) + ", " + nom(s.getRapporteur());
        String titre = admin ? "Soutenance · " + etudiant : "Soutenance de stage · " + etudiant;
        return new EvenementDto(EvenementDto.SOUTENANCE, titre, jury, s.getDateHeure(),
                s.getDureeMinutes(), s.getSalle(), stage.getId());
    }

    private String nom(com.iit.gestion_stages.entity.Enseignant e) {
        return e == null ? "à désigner" : e.getPrenom() + " " + e.getNom();
    }

    private String echapper(String texte) {
        return texte.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n");
    }
}
