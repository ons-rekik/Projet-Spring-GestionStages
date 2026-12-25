package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/** Exports CSV réservés à l'administration (ouverts directement par Excel : UTF-8 avec BOM, séparateur « ; »). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExportService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final EtudiantRepository etudiantRepository;
    private final StageRepository stageRepository;
    private final SoutenanceRepository soutenanceRepository;

    public String etudiants() {
        List<String> lignes = new java.util.ArrayList<>();
        lignes.add(Csv.ligne("Nom", "Prénom", "E-mail", "Matricule", "Filière", "Niveau"));
        etudiantRepository.findAll().stream()
                .sorted(Comparator.comparing(Etudiant::getNom, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .forEach(e -> lignes.add(Csv.ligne(e.getNom(), e.getPrenom(), e.getEmail(),
                        e.getMatricule(), e.getFiliere(), e.getNiveau())));
        return assembler(lignes);
    }

    public String stages() {
        List<String> lignes = new java.util.ArrayList<>();
        lignes.add(Csv.ligne("N°", "Étudiant", "E-mail", "Matricule", "Sujet", "Entreprise", "Encadrant",
                "Début", "Fin", "Statut", "Soutenance", "Salle"));
        for (Stage s : stageRepository.findAll().stream().sorted(Comparator.comparing(Stage::getId)).toList()) {
            Soutenance sout = soutenanceRepository.findByStageId(s.getId()).orElse(null);
            lignes.add(Csv.ligne(
                    String.valueOf(s.getId()),
                    nom(s.getEtudiant().getPrenom(), s.getEtudiant().getNom()),
                    s.getEtudiant().getEmail(),
                    s.getEtudiant().getMatricule(),
                    s.getSujet(),
                    s.getEntreprise().getNom(),
                    s.getEncadrant() == null ? "" : nom(s.getEncadrant().getPrenom(), s.getEncadrant().getNom()),
                    date(s.getDateDebut()),
                    date(s.getDateFin()),
                    libelle(s.getStatut()),
                    sout == null ? "" : dateHeure(sout.getDateHeure()),
                    sout == null ? "" : sout.getSalle()));
        }
        return assembler(lignes);
    }

    public String soutenances() {
        List<String> lignes = new java.util.ArrayList<>();
        lignes.add(Csv.ligne("Date", "Heure", "Durée (min)", "Salle", "Étudiant", "Sujet",
                "Encadrant", "Président", "Rapporteur"));
        soutenanceRepository.findAll().stream()
                .sorted(Comparator.comparing(Soutenance::getDateHeure, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(s -> {
                    Stage stage = s.getStage();
                    LocalDateTime quand = s.getDateHeure();
                    lignes.add(Csv.ligne(
                            quand == null ? "" : quand.format(DATE),
                            quand == null ? "" : quand.format(HEURE),
                            String.valueOf(s.getDureeMinutes()),
                            s.getSalle(),
                            nom(stage.getEtudiant().getPrenom(), stage.getEtudiant().getNom()),
                            stage.getSujet(),
                            enseignant(stage.getEncadrant()),
                            enseignant(s.getPresident()),
                            enseignant(s.getRapporteur())));
                });
        return assembler(lignes);
    }

    private String assembler(List<String> lignes) {
        return Csv.BOM + String.join(Csv.FIN_DE_LIGNE, lignes) + Csv.FIN_DE_LIGNE;
    }

    private String nom(String prenom, String nom) {
        return (prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom);
    }

    private String enseignant(Enseignant e) {
        return e == null ? "" : nom(e.getPrenom(), e.getNom());
    }

    private String date(LocalDate date) {
        return date == null ? "" : date.format(DATE);
    }

    private String dateHeure(LocalDateTime dateHeure) {
        return dateHeure == null ? "" : dateHeure.format(DATE) + " " + dateHeure.format(HEURE);
    }

    private String libelle(StatutStage statut) {
        if (statut == null) {
            return "";
        }
        return switch (statut) {
            case EN_ATTENTE -> "En attente";
            case EN_COURS -> "En cours";
            case TERMINE -> "Terminé";
            case SOUTENU -> "Soutenu";
            case VALIDE -> "Validé";
        };
    }
}
