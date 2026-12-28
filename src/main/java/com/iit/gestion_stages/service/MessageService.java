package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.MessageDto;
import com.iit.gestion_stages.dto.MessagesNonLusDto;
import com.iit.gestion_stages.entity.Message;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.Utilisateur;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.MessageRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Messagerie d'un stage : échanges entre l'étudiant et son encadrant. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MessageService {

    private final MessageRepository messageRepository;
    private final StageRepository stageRepository;
    private final NotificationService notificationService;

    public List<MessageDto> lister(Long stageId) {
        Stage stage = trouverStage(stageId);
        return messageRepository.findByStageIdOrderByDateEnvoiAsc(stageId).stream()
                .map(m -> versDto(m, stage)).toList();
    }

    @Transactional
    public MessageDto envoyer(Long stageId, Long auteurId, Role auteurRole, String contenu) {
        Stage stage = trouverStage(stageId);
        Utilisateur destinataire = destinataire(stage, auteurId, auteurRole);
        // L'autre participant n'est prévenu que s'il n'a pas déjà de message non lu : pas de rafale de notifications.
        boolean dejaPrevenu = messageRepository.countByStageIdAndLuFalseAndAuteurRoleNot(stageId, destinataireRole(auteurRole)) > 0;

        Message message = new Message();
        message.setStage(stage);
        message.setAuteurId(auteurId);
        message.setAuteurRole(auteurRole);
        message.setContenu(contenu.trim());
        Message enregistre = messageRepository.save(message);

        if (!dejaPrevenu) {
            Utilisateur auteur = auteurRole == Role.ETUDIANT ? stage.getEtudiant() : stage.getEncadrant();
            notificationService.notifierUtilisateur(TypeNotification.NOUVEAU_MESSAGE,
                    "Nouveau message de " + auteur.getPrenom() + " " + auteur.getNom()
                            + " sur le stage « " + stage.getSujet() + " ».",
                    destinataire.getId(), stageId);
        }
        return versDto(enregistre, stage);
    }

    /** Marque comme lus les messages reçus (ceux écrits par l'autre participant). */
    @Transactional
    public void marquerLus(Long stageId, Role lecteurRole) {
        trouverStage(stageId);
        for (Message m : messageRepository.findByStageIdOrderByDateEnvoiAsc(stageId)) {
            if (!m.isLu() && m.getAuteurRole() != lecteurRole) {
                m.setLu(true);
                messageRepository.save(m);
            }
        }
    }

    public MessagesNonLusDto nonLus(Long utilisateurId, Role role) {
        List<Stage> stages = switch (role) {
            case ETUDIANT -> stageRepository.findByEtudiantId(utilisateurId);
            case ENSEIGNANT -> stageRepository.findByEncadrantId(utilisateurId);
            case ADMIN -> List.of();
        };
        Map<Long, Long> parStage = new HashMap<>();
        long total = 0;
        for (Stage s : stages) {
            long n = messageRepository.countByStageIdAndLuFalseAndAuteurRoleNot(s.getId(), role);
            if (n > 0) {
                parStage.put(s.getId(), n);
                total += n;
            }
        }
        return new MessagesNonLusDto(total, parStage);
    }

    // ---------- Règles ----------

    private Utilisateur destinataire(Stage stage, Long auteurId, Role auteurRole) {
        if (auteurRole != Role.ETUDIANT && auteurRole != Role.ENSEIGNANT) {
            throw new AccessDeniedException("Seuls l'étudiant et son encadrant peuvent échanger des messages");
        }
        if (stage.getEncadrant() == null) {
            throw new BusinessException("Ce stage n'a pas encore d'encadrant : la messagerie sera disponible dès son affectation");
        }
        boolean participant = auteurRole == Role.ETUDIANT
                ? Objects.equals(stage.getEtudiant().getId(), auteurId)
                : Objects.equals(stage.getEncadrant().getId(), auteurId);
        if (!participant) {
            throw new AccessDeniedException("Accès refusé : ce stage ne vous concerne pas");
        }
        return auteurRole == Role.ETUDIANT ? stage.getEncadrant() : stage.getEtudiant();
    }

    private static Role destinataireRole(Role auteurRole) {
        return auteurRole == Role.ETUDIANT ? Role.ENSEIGNANT : Role.ETUDIANT;
    }

    private MessageDto versDto(Message m, Stage stage) {
        Utilisateur auteur = m.getAuteurRole() == Role.ETUDIANT ? stage.getEtudiant() : stage.getEncadrant();
        String nom = auteur == null ? "Ancien encadrant" : auteur.getPrenom() + " " + auteur.getNom();
        return new MessageDto(m.getId(), stage.getId(), m.getAuteurId(), m.getAuteurRole(), nom,
                m.getContenu(), m.getDateEnvoi(), m.isLu());
    }

    private Stage trouverStage(Long id) {
        return stageRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Stage", id));
    }
}
