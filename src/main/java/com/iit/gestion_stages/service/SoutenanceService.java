package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.SoutenanceCreateDto;
import com.iit.gestion_stages.dto.SoutenanceDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Organisation des soutenances par l'administration : date, durée, salle et jury
 * (jury = encadrant + président + rapporteur), avec détection des conflits.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SoutenanceService {

    private static final int DUREE_PAR_DEFAUT = 45;
    private static final int DUREE_MAX = 240;
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH);

    private final SoutenanceRepository soutenanceRepository;
    private final StageRepository stageRepository;
    private final EnseignantRepository enseignantRepository;
    private final NotificationService notificationService;

    /** Journal d'activité (facultatif : absent dans les tests qui construisent le service à la main). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private JournalActivite journal;

    private void journaliser(String action, Long stageId, String description) {
        JournalActivite.noter(journal, action, stageId, description);
    }

    public List<SoutenanceDto> lister() {
        return soutenanceRepository.findAll().stream()
                .sorted(Comparator.comparing(Soutenance::getDateHeure,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(DtoMapper::toDto).toList();
    }

    public SoutenanceDto obtenirParStage(Long stageId) {
        return DtoMapper.toDto(soutenanceRepository.findByStageId(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Soutenance du stage", stageId)));
    }

    /** Crée la soutenance du stage, ou la modifie si elle existe déjà. */
    @Transactional
    public SoutenanceDto planifier(Long stageId, SoutenanceCreateDto dto) {
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
        if (stage.getEncadrant() == null) {
            throw new BusinessException("Impossible de planifier : ce stage n'a pas encore d'encadrant");
        }
        if (stage.getStatut() != StatutStage.EN_COURS && stage.getStatut() != StatutStage.TERMINE) {
            throw new BusinessException("Seul un stage en cours ou prêt pour la soutenance peut être planifié");
        }
        if (!dto.dateHeure().isAfter(LocalDateTime.now())) {
            throw new BusinessException("La date de soutenance doit être dans le futur");
        }
        Enseignant president = trouverEnseignant(dto.presidentId());
        Enseignant rapporteur = trouverEnseignant(dto.rapporteurId());
        Enseignant encadrant = stage.getEncadrant();
        Set<Long> jury = new LinkedHashSet<>(List.of(president.getId(), rapporteur.getId(), encadrant.getId()));
        if (jury.size() < 3) {
            throw new BusinessException("Le jury doit comporter 3 enseignants différents (encadrant, président, rapporteur)");
        }
        int duree = dto.dureeMinutes() == null ? DUREE_PAR_DEFAUT : dto.dureeMinutes();
        String salle = dto.salle().trim();
        verifierConflits(stageId, dto.dateHeure(), duree, salle, jury);

        boolean modification = soutenanceRepository.findByStageId(stageId).isPresent();
        Soutenance soutenance = soutenanceRepository.findByStageId(stageId).orElseGet(Soutenance::new);
        soutenance.setStage(stage);
        soutenance.setDateHeure(dto.dateHeure());
        soutenance.setDureeMinutes(duree);
        soutenance.setSalle(salle);
        soutenance.setPresident(president);
        soutenance.setRapporteur(rapporteur);
        soutenance = soutenanceRepository.save(soutenance);

        String message = "Soutenance du stage « " + stage.getSujet() + " » "
                + (modification ? "modifiée" : "planifiée") + " le "
                + dto.dateHeure().format(FORMAT) + ", salle " + salle + " (" + duree + " min).";
        notificationService.notifierUtilisateur(TypeNotification.SOUTENANCE_PLANIFIEE, message,
                stage.getEtudiant().getId(), stageId);
        for (Long enseignantId : jury) {
            notificationService.notifierUtilisateur(TypeNotification.SOUTENANCE_PLANIFIEE, message,
                    enseignantId, stageId);
        }
        journaliser(JournalActivite.SOUTENANCE_PLANIFIEE, stageId, "Soutenance du stage « " + stage.getSujet() + " » "
                + (modification ? "modifiée" : "planifiée") + " le " + dto.dateHeure().format(FORMAT) + ", salle " + salle);
        return DtoMapper.toDto(soutenance);
    }

    @Transactional
    public void annuler(Long stageId) {
        Soutenance soutenance = soutenanceRepository.findByStageId(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Soutenance du stage", stageId));
        if (soutenance.getStage().getStatut() == StatutStage.SOUTENU
                || soutenance.getStage().getStatut() == StatutStage.VALIDE) {
            throw new BusinessException("Impossible d'annuler la soutenance d'un stage déjà soutenu");
        }
        // Stage.soutenance est en cascade ALL : sans détacher le lien côté Stage, Hibernate
        // « re-persiste » la soutenance supprimée au flush et la suppression est annulée.
        Stage stage = soutenance.getStage();
        String message = "La soutenance du stage « " + stage.getSujet() + " », prévue le "
                + soutenance.getDateHeure().format(FORMAT) + ", a été annulée. "
                + "Une nouvelle date vous sera communiquée.";
        Set<Long> destinataires = new LinkedHashSet<>();
        destinataires.add(stage.getEtudiant().getId());
        if (stage.getEncadrant() != null) destinataires.add(stage.getEncadrant().getId());
        if (soutenance.getPresident() != null) destinataires.add(soutenance.getPresident().getId());
        if (soutenance.getRapporteur() != null) destinataires.add(soutenance.getRapporteur().getId());

        stage.setSoutenance(null);
        soutenanceRepository.delete(soutenance);
        journaliser(JournalActivite.SOUTENANCE_ANNULEE, stageId, "Soutenance du stage « " + stage.getSujet() + " » annulée");

        for (Long destinataireId : destinataires) {
            notificationService.notifierUtilisateur(TypeNotification.SOUTENANCE_PLANIFIEE, message,
                    destinataireId, stageId);
        }
    }

    // ---------- Conflits : salle, jury ----------

    private void verifierConflits(Long stageId, LocalDateTime debut, int duree, String salle, Set<Long> jury) {
        LocalDateTime fin = debut.plusMinutes(duree);
        // Une soutenance dure au plus DUREE_MAX minutes : on ne regarde que celles qui peuvent chevaucher.
        List<Soutenance> candidates = soutenanceRepository
                .findByDateHeureBetween(debut.minusMinutes(DUREE_MAX), fin);
        for (Soutenance autre : candidates) {
            if (autre.getStage().getId().equals(stageId)) {
                continue;
            }
            LocalDateTime autreDebut = autre.getDateHeure();
            LocalDateTime autreFin = autreDebut.plusMinutes(autre.getDureeMinutes());
            boolean chevauche = autreDebut.isBefore(fin) && debut.isBefore(autreFin);
            if (!chevauche) {
                continue;
            }
            if (autre.getSalle() != null && autre.getSalle().equalsIgnoreCase(salle)) {
                throw new BusinessException("La salle " + salle + " est déjà occupée de "
                        + autreDebut.format(DateTimeFormatter.ofPattern("HH:mm")) + " à "
                        + autreFin.format(DateTimeFormatter.ofPattern("HH:mm")));
            }
            Set<Long> juryAutre = new LinkedHashSet<>();
            if (autre.getStage().getEncadrant() != null) juryAutre.add(autre.getStage().getEncadrant().getId());
            if (autre.getPresident() != null) juryAutre.add(autre.getPresident().getId());
            if (autre.getRapporteur() != null) juryAutre.add(autre.getRapporteur().getId());
            for (Long membre : jury) {
                if (juryAutre.contains(membre)) {
                    Enseignant e = trouverEnseignant(membre);
                    throw new BusinessException(e.getPrenom() + " " + e.getNom()
                            + " participe déjà à une autre soutenance à ce créneau");
                }
            }
        }
    }

    private Enseignant trouverEnseignant(Long id) {
        return enseignantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enseignant", id));
    }
}
