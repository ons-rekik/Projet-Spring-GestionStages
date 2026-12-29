package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EtapeProgressionRepository;
import com.iit.gestion_stages.repository.LivrableRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import com.iit.gestion_stages.repository.ObservationRepository;
import com.iit.gestion_stages.repository.ReunionRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * Règles de propriété : « cet utilisateur a-t-il le droit de toucher à cette donnée ? ».
 * <ul>
 *   <li>ADMIN : tout ;</li>
 *   <li>ETUDIANT : uniquement son propre stage ;</li>
 *   <li>ENSEIGNANT : uniquement les stages dont il est l'encadrant, et ses propres demandes.</li>
 * </ul>
 * L'identité vient du jeton JWT (jamais d'un paramètre envoyé par le navigateur).
 * Un refus lève {@link AccessDeniedException} (réponse 403).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccesService {

    /** Utilisateur connecté, tel que décrit par son jeton. */
    public record Acteur(Long id, Role role) {
        public boolean estAdmin() {
            return role == Role.ADMIN;
        }
    }

    private final StageRepository stageRepository;
    private final EtapeProgressionRepository etapeRepository;
    private final LivrableRepository livrableRepository;
    private final ReunionRepository reunionRepository;
    private final ObservationRepository observationRepository;
    private final DemandeEncadrementRepository demandeRepository;
    private final SoutenanceRepository soutenanceRepository;
    private final NotificationRepository notificationRepository;

    /** Lit l'identité et le rôle dans le jeton ; refuse toute requête sans jeton valide. */
    public Acteur acteur(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("Authentification requise");
        }
        try {
            return new Acteur(Long.valueOf(jwt.getSubject()), Role.valueOf(jwt.getClaimAsString("role")));
        } catch (RuntimeException e) {
            throw new AccessDeniedException("Jeton invalide");
        }
    }

    /** Réservé à l'administration. */
    public void verifierAdmin(Authentication authentication) {
        if (!acteur(authentication).estAdmin()) {
            throw new AccessDeniedException("Accès refusé : réservé à l'administration");
        }
    }

    // ---------- Stage et ses sous-éléments ----------

    public void verifierStage(Long stageId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
        autoriserSurStage(stage, acteur);
    }

    public void verifierEtape(Long etapeId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        Stage stage = etapeRepository.findById(etapeId)
                .orElseThrow(() -> new ResourceNotFoundException("Étape", etapeId)).getStage();
        autoriserSurStage(stage, acteur);
    }

    public void verifierLivrable(Long livrableId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        Stage stage = livrableRepository.findById(livrableId)
                .orElseThrow(() -> new ResourceNotFoundException("Livrable", livrableId)).getStage();
        autoriserSurStage(stage, acteur);
    }

    public void verifierReunion(Long reunionId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        Stage stage = reunionRepository.findById(reunionId)
                .orElseThrow(() -> new ResourceNotFoundException("Réunion", reunionId)).getStage();
        autoriserSurStage(stage, acteur);
    }

    public void verifierObservation(Long observationId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        Stage stage = observationRepository.findById(observationId)
                .orElseThrow(() -> new ResourceNotFoundException("Observation", observationId)).getStage();
        autoriserSurStage(stage, acteur);
    }

    private void autoriserSurStage(Stage stage, Acteur acteur) {
        boolean autorise = switch (acteur.role()) {
            case ETUDIANT -> stage.getEtudiant() != null && Objects.equals(stage.getEtudiant().getId(), acteur.id());
            case ENSEIGNANT -> stage.getEncadrant() != null && Objects.equals(stage.getEncadrant().getId(), acteur.id());
            case ADMIN -> true;
        };
        if (!autorise) {
            throw new AccessDeniedException("Accès refusé : ce stage ne vous concerne pas");
        }
    }

    // ---------- Soutenance ----------

    /** Sans lever d'exception : ce stage est-il celui de cet étudiant ? (filtrage des listes) */
    public boolean estStageDe(Long stageId, Acteur acteur) {
        return stageRepository.findById(stageId)
                .map(st -> st.getEtudiant() != null && Objects.equals(st.getEtudiant().getId(), acteur.id()))
                .orElse(false);
    }

    /** La soutenance d'un stage est visible par ses acteurs du stage et par les membres de son jury. */
    public void verifierSoutenance(Long stageId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
        try {
            autoriserSurStage(stage, acteur);
        } catch (AccessDeniedException refus) {
            boolean membreDuJury = acteur.role() == Role.ENSEIGNANT && soutenanceRepository.findByStageId(stageId)
                    .map(s -> estJury(s.getPresident() == null ? null : s.getPresident().getId(),
                            s.getRapporteur() == null ? null : s.getRapporteur().getId(), acteur.id()))
                    .orElse(false);
            if (!membreDuJury) {
                throw refus;
            }
        }
    }

    private boolean estJury(Long presidentId, Long rapporteurId, Long enseignantId) {
        return Objects.equals(presidentId, enseignantId) || Objects.equals(rapporteurId, enseignantId);
    }

    // ---------- Demandes d'encadrement ----------

    /** Seul l'enseignant visé par une demande peut y répondre. */
    public void verifierDemande(Long demandeId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        DemandeEncadrement demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new ResourceNotFoundException("Demande d'encadrement", demandeId));
        if (acteur.role() != Role.ENSEIGNANT || !Objects.equals(demande.getEnseignant().getId(), acteur.id())) {
            throw new AccessDeniedException("Accès refusé : cette demande ne vous est pas adressée");
        }
    }

    /** L'identifiant d'enseignant reçu du navigateur doit être celui de la personne connectée. */
    public void verifierEnseignant(Long enseignantId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return;
        }
        if (acteur.role() != Role.ENSEIGNANT || !Objects.equals(enseignantId, acteur.id())) {
            throw new AccessDeniedException("Accès refusé : vous ne pouvez agir que pour votre propre compte");
        }
    }

    // ---------- Notifications ----------

    /** À qui s'adresse la lecture demandée : l'administration choisit, les autres ne lisent que les leurs. */
    public record CibleNotifications(Long destinataireId, Role role) {}

    public CibleNotifications cibleNotifications(Authentication authentication, Long destinataireId, Role role) {
        Acteur acteur = acteur(authentication);
        if (acteur.estAdmin()) {
            return new CibleNotifications(destinataireId, role);
        }
        return new CibleNotifications(acteur.id(), null);
    }

    public void verifierNotification(Long notificationId, Authentication authentication) {
        Acteur acteur = acteur(authentication);
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        boolean pourMoi = Objects.equals(n.getDestinataireId(), acteur.id()) && acteur.role() != Role.ADMIN;
        boolean pourAdmin = acteur.estAdmin() && n.getDestinataireRole() == Role.ADMIN;
        if (!pourMoi && !pourAdmin) {
            throw new AccessDeniedException("Accès refusé : cette notification ne vous est pas destinée");
        }
    }
}
