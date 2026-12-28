package com.iit.gestion_stages.dto;

import com.iit.gestion_stages.entity.*;

public final class DtoMapper {

    private DtoMapper() {}

    private static String nomComplet(Utilisateur u) {
        return u == null ? null : u.getPrenom() + " " + u.getNom();
    }

    public static EtudiantDto toDto(Etudiant e) {
        return new EtudiantDto(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(),
                e.getRole(), e.getMatricule(), e.getFiliere(), e.getNiveau());
    }

    public static EvaluationDto toDto(Evaluation e) {
        return new EvaluationDto(e.getId(), e.getStage().getId(), e.getNote(), e.getAppreciation(), e.getDateEvaluation());
    }

    public static EnseignantDto toDto(Enseignant e) {
        return new EnseignantDto(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(),
                e.getRole(), e.getSpecialite(), e.getDepartement(), e.getCapaciteMax());
    }

    public static EntrepriseDto toDto(Entreprise e) {
        return new EntrepriseDto(e.getId(), e.getNom(), e.getAdresse(), e.getSecteur(),
                e.getEmail(), e.getTelephone(), e.getTuteur());
    }

    public static StageDto toDto(Stage s) {
        Etudiant etudiant = s.getEtudiant();
        Enseignant encadrant = s.getEncadrant();
        Entreprise entreprise = s.getEntreprise();
        return new StageDto(
                s.getId(), s.getSujet(), s.getDateDebut(), s.getDateFin(), s.getStatut(),
                etudiant.getId(), nomComplet(etudiant),
                encadrant == null ? null : encadrant.getId(), nomComplet(encadrant),
                entreprise.getId(), entreprise.getNom(), s.getAnneeUniversitaire());
    }

    public static ReunionDto toDto(Reunion r) {
        return new ReunionDto(r.getId(), r.getDate(), r.getLieu(), r.getCompteRendu());
    }

    public static ObservationDto toDto(Observation o) {
        Enseignant auteur = o.getAuteur();
        return new ObservationDto(o.getId(), o.getContenu(), o.getRecommandation(), o.getDate(),
                auteur == null ? null : auteur.getId(), nomComplet(auteur));
    }

    public static EtapeDto toDto(EtapeProgression e) {
        return new EtapeDto(e.getId(), e.getTitre(), e.getDescription(), e.getStatut(), e.isValidee());
    }

    public static LivrableDto toDto(Livrable l) {
        return new LivrableDto(l.getId(), l.getTitre(), l.getLien(), l.getNomFichier(),
                l.getTypeFichier(), l.getTailleFichier(), l.getDateDepot(),
                l.getEtape() == null ? null : l.getEtape().getId(),
                l.getEtape() == null ? null : l.getEtape().getTitre());
    }

    public static DemandeEncadrementDto toDto(DemandeEncadrement d) {
        Stage s = d.getStage();
        Enseignant e = d.getEnseignant();
        return new DemandeEncadrementDto(
                d.getId(), s.getId(), s.getSujet(), nomComplet(s.getEtudiant()),
                e.getId(), nomComplet(e), d.getOrdre(), d.getTour(), d.getStatut(),
                d.getDateEnvoi(), d.getDateReponse(), d.getMotifRefus());
    }

    public static NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getMessage(), n.getStageId(),
                n.isLue(), n.getDateCreation());
    }

    public static SoutenanceDto toDto(Soutenance so) {
        Stage s = so.getStage();
        Enseignant encadrant = s.getEncadrant();
        Enseignant president = so.getPresident();
        Enseignant rapporteur = so.getRapporteur();
        return new SoutenanceDto(
                so.getId(), s.getId(), s.getSujet(), nomComplet(s.getEtudiant()),
                encadrant == null ? null : encadrant.getId(), nomComplet(encadrant),
                so.getDateHeure(), so.getDureeMinutes(), so.getSalle(),
                president == null ? null : president.getId(), nomComplet(president),
                rapporteur == null ? null : rapporteur.getId(), nomComplet(rapporteur));
    }
}
