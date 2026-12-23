package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Rappels automatiques : 7 jours puis 1 jour avant chaque soutenance (étudiant, encadrant, jury). */
@Service
@RequiredArgsConstructor
public class RappelSoutenanceService {

    private static final int[] JOURS = {7, 1};
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH);

    private final SoutenanceRepository soutenanceRepository;
    private final NotificationService notificationService;

    /** Tous les jours à 08h00. */
    @Scheduled(cron = "0 0 8 * * *")
    public void envoyerRappelsPlanifies() {
        envoyerRappels();
    }

    /** Renvoie le nombre de notifications réellement créées (les doublons sont ignorés). */
    @Transactional
    public int envoyerRappels() {
        int envoyees = 0;
        LocalDate aujourdhui = LocalDate.now();
        for (int jours : JOURS) {
            LocalDate jour = aujourdhui.plusDays(jours);
            List<Soutenance> soutenances = soutenanceRepository
                    .findByDateHeureBetween(jour.atStartOfDay(), jour.plusDays(1).atStartOfDay());
            String marqueur = "[J-" + jours + "]";
            for (Soutenance s : soutenances) {
                Stage stage = s.getStage();
                String message = "Soutenance du stage « " + stage.getSujet() + " » le "
                        + s.getDateHeure().format(FORMAT) + ", salle " + s.getSalle() + ".";
                if (notificationService.notifierUneFois(TypeNotification.SOUTENANCE_PROCHE, marqueur,
                        message, stage.getEtudiant().getId(), stage.getId())) {
                    envoyees++;
                }
                if (stage.getEncadrant() != null && notificationService.notifierUneFois(
                        TypeNotification.SOUTENANCE_PROCHE, marqueur, message,
                        stage.getEncadrant().getId(), stage.getId())) {
                    envoyees++;
                }
                if (s.getPresident() != null && notificationService.notifierUneFois(
                        TypeNotification.SOUTENANCE_PROCHE, marqueur, message,
                        s.getPresident().getId(), stage.getId())) {
                    envoyees++;
                }
                if (s.getRapporteur() != null && notificationService.notifierUneFois(
                        TypeNotification.SOUTENANCE_PROCHE, marqueur, message,
                        s.getRapporteur().getId(), stage.getId())) {
                    envoyees++;
                }
            }
        }
        return envoyees;
    }
}
