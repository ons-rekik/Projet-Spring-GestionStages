package com.iit.gestion_stages.service;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.entity.Historique;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.repository.HistoriqueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Journal d'activité : enregistre qui a fait quoi, sur quel stage et quand.
 * L'acteur est lu dans la session de sécurité en cours (API JWT ou pages Thymeleaf) ;
 * sans utilisateur connecté (tâche planifiée, démarrage), l'action est attribuée au « système ».
 * Aucun mot de passe ni jeton n'est jamais écrit dans le journal.
 */
@Component
@RequiredArgsConstructor
public class JournalActivite {

    public static final String STAGE_CREE = "STAGE_CREE";
    public static final String STAGE_MODIFIE = "STAGE_MODIFIE";
    public static final String STAGE_SUPPRIME = "STAGE_SUPPRIME";
    public static final String ENCADRANT_AFFECTE = "ENCADRANT_AFFECTE";
    public static final String STATUT_CHANGE = "STATUT_CHANGE";
    public static final String PRET_SOUTENANCE = "PRET_SOUTENANCE";
    public static final String STAGE_SOUTENU = "STAGE_SOUTENU";
    public static final String ENCADRANTS_PROPOSES = "ENCADRANTS_PROPOSES";
    public static final String ENCADREMENT_ACCEPTE = "ENCADREMENT_ACCEPTE";
    public static final String ENCADREMENT_REFUSE = "ENCADREMENT_REFUSE";
    public static final String STAGE_VALIDE = "STAGE_VALIDE";
    public static final String EVALUATION_MODIFIEE = "EVALUATION_MODIFIEE";
    public static final String ETAPE_VALIDEE = "ETAPE_VALIDEE";
    public static final String CORRECTION_DEMANDEE = "CORRECTION_DEMANDEE";
    public static final String SOUTENANCE_PLANIFIEE = "SOUTENANCE_PLANIFIEE";
    public static final String SOUTENANCE_ANNULEE = "SOUTENANCE_ANNULEE";

    /** Libellés affichés dans le journal et dans le filtre « Action ». */
    public static final Map<String, String> LIBELLES = new LinkedHashMap<>();

    static {
        LIBELLES.put(STAGE_CREE, "Stage créé");
        LIBELLES.put(STAGE_MODIFIE, "Stage modifié");
        LIBELLES.put(STAGE_SUPPRIME, "Stage supprimé");
        LIBELLES.put(ENCADRANT_AFFECTE, "Encadrant affecté");
        LIBELLES.put(STATUT_CHANGE, "Statut modifié");
        LIBELLES.put(PRET_SOUTENANCE, "Prêt pour la soutenance");
        LIBELLES.put(STAGE_SOUTENU, "Stage soutenu");
        LIBELLES.put(ENCADRANTS_PROPOSES, "Encadrants proposés");
        LIBELLES.put(ENCADREMENT_ACCEPTE, "Encadrement accepté");
        LIBELLES.put(ENCADREMENT_REFUSE, "Encadrement refusé");
        LIBELLES.put(STAGE_VALIDE, "Stage validé");
        LIBELLES.put(EVALUATION_MODIFIEE, "Évaluation modifiée");
        LIBELLES.put(ETAPE_VALIDEE, "Étape validée");
        LIBELLES.put(CORRECTION_DEMANDEE, "Correction demandée");
        LIBELLES.put(SOUTENANCE_PLANIFIEE, "Soutenance planifiée");
        LIBELLES.put(SOUTENANCE_ANNULEE, "Soutenance annulée");
    }

    private static final int TAILLE_MAX = 500;

    private final HistoriqueRepository historiqueRepository;

    public void enregistrer(String action, Long stageId, String description) {
        Historique h = new Historique();
        h.setAction(action);
        h.setStageId(stageId);
        h.setDescription(description == null ? null
                : description.length() > TAILLE_MAX ? description.substring(0, TAILLE_MAX - 1) + "…" : description);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            h.setActeurId(Long.valueOf(jwt.getSubject()));
            h.setActeurRole(Role.valueOf(jwt.getClaimAsString("role")));
        } else if (auth != null && auth.getPrincipal() instanceof UtilisateurPrincipal p) {
            h.setActeurId(p.id());
            h.setActeurRole(p.role());
        }
        historiqueRepository.save(h);
    }

    /** Écriture sans risque : ne fait rien si le journal n'est pas branché (tests qui construisent le service à la main). */
    public static void noter(JournalActivite journal, String action, Long stageId, String description) {
        if (journal != null) {
            journal.enregistrer(action, stageId, description);
        }
    }
}
