package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.NotificationDto;
import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Notifications internes. Deux sortes de destinataires :
 * une personne précise (destinataireId) ou tout un rôle (ex. ADMIN : le compte admin n'est pas en base).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;

    // ---------- Création (appelée par les autres services) ----------

    @Transactional
    public void notifierUtilisateur(TypeNotification type, String message, Long destinataireId, Long stageId) {
        Notification n = nouvelle(type, message, stageId);
        n.setDestinataireId(destinataireId);
        notificationRepository.save(n);
    }

    @Transactional
    public void notifierRole(TypeNotification type, String message, Role role, Long stageId) {
        Notification n = nouvelle(type, message, stageId);
        n.setDestinataireRole(role);
        notificationRepository.save(n);
    }

    /**
     * N'envoie la notification que si aucune notification du même type, du même stage et
     * commençant par le même marqueur (ex. "[J-7]") n'existe déjà pour ce destinataire.
     * Sert aux rappels de soutenance, pour ne jamais les envoyer deux fois.
     */
    @Transactional
    public boolean notifierUneFois(TypeNotification type, String marqueur, String message,
                                   Long destinataireId, Long stageId) {
        boolean dejaEnvoyee = notificationRepository.findByDestinataireIdOrderByDateCreationDesc(destinataireId)
                .stream()
                .anyMatch(n -> n.getType() == type
                        && stageId.equals(n.getStageId())
                        && n.getMessage() != null && n.getMessage().startsWith(marqueur));
        if (dejaEnvoyee) {
            return false;
        }
        notifierUtilisateur(type, marqueur + " " + message, destinataireId, stageId);
        return true;
    }

    /**
     * Comme {@link #notifierUneFois}, mais pour un rôle entier (ex. toute l'administration) :
     * rien n'est envoyé si une notification du même type et du même stage commençant par ce marqueur existe déjà.
     */
    @Transactional
    public boolean notifierRoleUneFois(TypeNotification type, String marqueur, String message,
                                       Role role, Long stageId) {
        boolean dejaEnvoyee = notificationRepository.findByDestinataireRoleOrderByDateCreationDesc(role)
                .stream()
                .anyMatch(n -> n.getType() == type
                        && stageId.equals(n.getStageId())
                        && n.getMessage() != null && n.getMessage().startsWith(marqueur));
        if (dejaEnvoyee) {
            return false;
        }
        notifierRole(type, marqueur + " " + message, role, stageId);
        return true;
    }

    // ---------- Consultation ----------

    public List<NotificationDto> lister(Long destinataireId, Role role) {
        List<Notification> liste;
        if (role != null) {
            liste = notificationRepository.findByDestinataireRoleOrderByDateCreationDesc(role);
        } else if (destinataireId != null) {
            liste = notificationRepository.findByDestinataireIdOrderByDateCreationDesc(destinataireId);
        } else {
            throw new BusinessException("Précisez le destinataire (destinataireId) ou le rôle (role)");
        }
        return liste.stream().map(DtoMapper::toDto).toList();
    }

    public long compterNonLues(Long destinataireId, Role role) {
        if (role != null) {
            return notificationRepository.countByDestinataireRoleAndLueFalse(role);
        }
        if (destinataireId != null) {
            return notificationRepository.countByDestinataireIdAndLueFalse(destinataireId);
        }
        throw new BusinessException("Précisez le destinataire (destinataireId) ou le rôle (role)");
    }

    // ---------- Lecture ----------

    @Transactional
    public NotificationDto marquerLue(Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        n.setLue(true);
        return DtoMapper.toDto(notificationRepository.save(n));
    }

    @Transactional
    public int toutMarquerLu(Long destinataireId, Role role) {
        List<Notification> liste;
        if (role != null) {
            liste = notificationRepository.findByDestinataireRoleOrderByDateCreationDesc(role);
        } else if (destinataireId != null) {
            liste = notificationRepository.findByDestinataireIdOrderByDateCreationDesc(destinataireId);
        } else {
            throw new BusinessException("Précisez le destinataire (destinataireId) ou le rôle (role)");
        }
        List<Notification> nonLues = liste.stream().filter(n -> !n.isLue()).toList();
        nonLues.forEach(n -> n.setLue(true));
        notificationRepository.saveAll(nonLues);
        return nonLues.size();
    }

    private Notification nouvelle(TypeNotification type, String message, Long stageId) {
        Notification n = new Notification();
        n.setType(type);
        n.setMessage(message != null && message.length() > 500 ? message.substring(0, 500) : message);
        n.setStageId(stageId);
        return n;
    }
}
