package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Rappels automatiques pour les demandes d'encadrement restées sans réponse :
 * après 3 jours, rappel à l'enseignant ; après 7 jours, second rappel et alerte à l'administration,
 * qui peut relancer l'enseignant ou affecter directement un autre encadrant.
 */
@Service
@RequiredArgsConstructor
public class RappelEncadrementService {

    static final int PREMIER_RAPPEL_JOURS = 3;
    static final int SECOND_RAPPEL_JOURS = 7;

    private final DemandeEncadrementRepository demandeRepository;
    private final NotificationService notificationService;

    /** Tous les jours à 08h30. */
    @Scheduled(cron = "0 30 8 * * *")
    public void envoyerRappelsPlanifies() {
        envoyerRappels();
    }

    /** Renvoie le nombre de notifications réellement créées (les doublons sont ignorés). */
    @Transactional
    public int envoyerRappels() {
        int envoyees = 0;
        LocalDateTime maintenant = LocalDateTime.now();
        for (DemandeEncadrement demande : demandeRepository.findAll()) {
            if (demande.getStatut() != StatutDemande.EN_ATTENTE || demande.getDateEnvoi() == null) {
                continue;
            }
            long jours = Duration.between(demande.getDateEnvoi(), maintenant).toDays();
            Stage stage = demande.getStage();
            Long enseignantId = demande.getEnseignant().getId();
            String enseignant = demande.getEnseignant().getPrenom() + " " + demande.getEnseignant().getNom();
            String etudiant = stage.getEtudiant().getPrenom() + " " + stage.getEtudiant().getNom();

            if (jours >= SECOND_RAPPEL_JOURS) {
                String marqueur = "[Rappel J+" + SECOND_RAPPEL_JOURS + " #" + demande.getId() + "]";
                if (notificationService.notifierUneFois(TypeNotification.DEMANDE_ENCADREMENT, marqueur,
                        "La demande d'encadrement du stage « " + stage.getSujet() + " » de " + etudiant
                                + " attend votre réponse depuis " + jours + " jours.",
                        enseignantId, stage.getId())) {
                    envoyees++;
                }
                if (notificationService.notifierRoleUneFois(TypeNotification.DEMANDE_ENCADREMENT, marqueur,
                        enseignant + " n'a pas répondu depuis " + jours + " jours à la demande d'encadrement du stage « "
                                + stage.getSujet() + " » de " + etudiant
                                + ". Relancez l'enseignant ou affectez directement un autre encadrant.",
                        Role.ADMIN, stage.getId())) {
                    envoyees++;
                }
            } else if (jours >= PREMIER_RAPPEL_JOURS) {
                String marqueur = "[Rappel J+" + PREMIER_RAPPEL_JOURS + " #" + demande.getId() + "]";
                if (notificationService.notifierUneFois(TypeNotification.DEMANDE_ENCADREMENT, marqueur,
                        "Rappel : la demande d'encadrement du stage « " + stage.getSujet() + " » de " + etudiant
                                + " attend votre réponse depuis " + jours + " jours.",
                        enseignantId, stage.getId())) {
                    envoyees++;
                }
            }
        }
        return envoyees;
    }
}
