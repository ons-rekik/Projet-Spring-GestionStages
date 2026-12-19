package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import jakarta.persistence.EntityManager;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/** Fabrique de données de test (emails uniques, objets déjà persistés). */
final class JeuDeDonnees {

    private static final AtomicInteger COMPTEUR = new AtomicInteger();

    private JeuDeDonnees() {
    }

    static Enseignant enseignant(EntityManager em) {
        int n = COMPTEUR.incrementAndGet();
        Enseignant e = new Enseignant();
        e.setNom("NomEns" + n);
        e.setPrenom("PrenomEns" + n);
        e.setEmail("enseignant" + n + "@iit.tn");
        e.setMotDePasse("secret");
        e.setSpecialite("Java");
        e.setDepartement("Informatique");
        em.persist(e);
        return e;
    }

    static Etudiant etudiant(EntityManager em) {
        int n = COMPTEUR.incrementAndGet();
        Etudiant e = new Etudiant();
        e.setNom("NomEtu" + n);
        e.setPrenom("PrenomEtu" + n);
        e.setEmail("etudiant" + n + "@iit.tn");
        e.setMotDePasse("secret");
        e.setMatricule("M" + n);
        e.setFiliere("GL");
        e.setNiveau("3");
        em.persist(e);
        return e;
    }

    static Entreprise entreprise(EntityManager em) {
        int n = COMPTEUR.incrementAndGet();
        Entreprise e = new Entreprise();
        e.setNom("Entreprise " + n);
        em.persist(e);
        return e;
    }

    /** Un stage complet (avec son étudiant et son entreprise), déjà persisté. */
    static Stage stage(EntityManager em) {
        int n = COMPTEUR.incrementAndGet();
        Stage s = new Stage();
        s.setSujet("Sujet de stage " + n);
        s.setEtudiant(etudiant(em));
        s.setEntreprise(entreprise(em));
        em.persist(s);
        return s;
    }

    static DemandeEncadrement demande(EntityManager em, Stage stage, Enseignant enseignant,
                                      int tour, int ordre, StatutDemande statut) {
        DemandeEncadrement d = new DemandeEncadrement();
        d.setStage(stage);
        d.setEnseignant(enseignant);
        d.setTour(tour);
        d.setOrdre(ordre);
        d.setStatut(statut);
        d.setDateEnvoi(LocalDateTime.of(2027, 5, 10, 9, 0).plusMinutes(ordre));
        em.persist(d);
        return d;
    }
}