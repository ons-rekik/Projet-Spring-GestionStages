package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.service.EtapeService;
import com.iit.gestion_stages.service.LivrableService;
import com.iit.gestion_stages.service.ObservationService;
import com.iit.gestion_stages.service.StageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Données communes à toutes les vues MVC (layout, barre de navigation, panneau étudiant) :
 * - cheminCourant : URL de la page, pour mettre en surbrillance le menu actif ;
 * - initiales : initiales de l'utilisateur connecté (avatar) ;
 * - profil : résumé du stage de l'étudiant connecté (null pour les autres rôles).
 */
@ControllerAdvice(basePackages = "com.iit.gestion_stages.controller.mvc")
public class LayoutAdvice {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final StageService stageService;
    private final EtapeService etapeService;
    private final LivrableService livrableService;
    private final ObservationService observationService;

    public LayoutAdvice(StageService stageService,
                        EtapeService etapeService,
                        LivrableService livrableService,
                        ObservationService observationService) {
        this.stageService = stageService;
        this.etapeService = etapeService;
        this.livrableService = livrableService;
        this.observationService = observationService;
    }

    /** Résumé du stage de l'étudiant, affiché dans le panneau de gauche et sur les onglets. */
    public record ProfilEtudiant(Long stageId,
                                 String statutLibelle,
                                 String statutClasse,
                                 int pourcentage,
                                 String entrepriseNom,
                                 String encadrantNom,
                                 String periode,
                                 int nbLivrables,
                                 int nbObservations) {
    }

    @ModelAttribute("cheminCourant")
    public String cheminCourant(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("initiales")
    public String initiales(@AuthenticationPrincipal UtilisateurPrincipal utilisateur) {
        if (utilisateur == null) {
            return null;
        }
        return premiereLettre(utilisateur.prenom()) + premiereLettre(utilisateur.nom());
    }

    @ModelAttribute("profil")
    public ProfilEtudiant profil(@AuthenticationPrincipal UtilisateurPrincipal utilisateur) {
        if (utilisateur == null || utilisateur.role() != Role.ETUDIANT) {
            return null;
        }
        try {
            List<StageDto> stages = stageService.listerParEtudiant(utilisateur.id());
            if (stages.isEmpty()) {
                return null;
            }
            StageDto stage = stages.get(0);

            List<EtapeDto> etapes = etapeService.listerParStage(stage.id());
            long validees = etapes.stream().filter(EtapeDto::validee).count();
            int pourcentage = etapes.isEmpty() ? 0 : (int) (validees * 100 / etapes.size());

            String statutLibelle;
            String statutClasse;
            switch (stage.statut()) {
                case EN_COURS -> {
                    statutLibelle = "Stage en cours";
                    statutClasse = "cours";
                }
                case TERMINE -> {
                    statutLibelle = "Stage terminé";
                    statutClasse = "termine";
                }
                case SOUTENU -> {
                    statutLibelle = "Stage soutenu";
                    statutClasse = "soutenu";
                }
                case VALIDE -> {
                    statutLibelle = "Stage validé";
                    statutClasse = "valide";
                }
                default -> {
                    statutLibelle = "Stage en attente";
                    statutClasse = "attente";
                }
            }

            String encadrant = stage.encadrantId() != null ? stage.encadrantNomComplet() : "Non affecté";

            return new ProfilEtudiant(
                    stage.id(),
                    statutLibelle,
                    statutClasse,
                    pourcentage,
                    stage.entrepriseNom(),
                    encadrant,
                    formaterPeriode(stage.dateDebut(), stage.dateFin()),
                    livrableService.listerParStage(stage.id()).size(),
                    observationService.listerParStage(stage.id()).size());
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private String formaterPeriode(LocalDate debut, LocalDate fin) {
        if (debut == null && fin == null) {
            return "Période non définie";
        }
        String d = debut != null ? debut.format(FORMAT_DATE) : "?";
        String f = fin != null ? fin.format(FORMAT_DATE) : "?";
        return d + " → " + f;
    }

    private String premiereLettre(String texte) {
        return (texte == null || texte.isBlank()) ? "" : texte.trim().substring(0, 1).toUpperCase();
    }
}