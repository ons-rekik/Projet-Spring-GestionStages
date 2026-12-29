package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Rappels des demandes d'encadrement sans réponse : 3 jours (enseignant), 7 jours (enseignant + administration). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class RappelEncadrementServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private DemandeEncadrementRepository demandeRepository;
    @Autowired private NotificationRepository notificationRepository;

    private RappelEncadrementService service;
    private Enseignant enseignant;
    private Stage stage;
    private int ordre;

    @BeforeEach
    void preparer() {
        service = new RappelEncadrementService(demandeRepository, new NotificationService(notificationRepository));
        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Khelifi");
        etudiant.setPrenom("Yasmine");
        etudiant.setEmail("yasmine.khelifi@iit.tn");
        etudiant.setMotDePasse("secret");
        etudiant.setMatricule("M1");
        em.persist(etudiant);
        enseignant = new Enseignant();
        enseignant.setNom("Mansour");
        enseignant.setPrenom("Karim");
        enseignant.setEmail("karim@iit.tn");
        enseignant.setMotDePasse("secret");
        em.persist(enseignant);
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("TechCorp");
        em.persist(entreprise);
        stage = new Stage();
        stage.setSujet("Plateforme de réservation de rendez-vous médicaux");
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        em.persist(stage);
    }

    @Test
    void avantTroisJoursAucunRappel() {
        demande(StatutDemande.EN_ATTENTE, 2);

        assertThat(service.envoyerRappels()).isZero();
        assertThat(delEnseignant()).isEmpty();
        assertThat(delAdmin()).isEmpty();
    }

    @Test
    void apresTroisJoursLEnseignantEstRelanceMaisPasLAdministration() {
        demande(StatutDemande.EN_ATTENTE, 3);

        assertThat(service.envoyerRappels()).isEqualTo(1);
        assertThat(delEnseignant()).hasSize(1);
        assertThat(delEnseignant().get(0).getMessage()).contains("attend votre réponse depuis 3 jours");
        assertThat(delAdmin()).isEmpty();
    }

    @Test
    void apresSeptJoursLEnseignantEtLAdministrationSontPrevenus() {
        demande(StatutDemande.EN_ATTENTE, 8);

        assertThat(service.envoyerRappels()).isEqualTo(2);
        assertThat(delEnseignant()).hasSize(1);
        assertThat(delAdmin()).hasSize(1);
        assertThat(delAdmin().get(0).getMessage())
                .contains("Karim Mansour n'a pas répondu depuis 8 jours")
                .contains("affectez directement un autre encadrant");
    }

    @Test
    void unRappelNEstJamaisEnvoyeDeuxFois() {
        demande(StatutDemande.EN_ATTENTE, 8);

        assertThat(service.envoyerRappels()).isEqualTo(2);
        assertThat(service.envoyerRappels()).isZero();
        assertThat(delEnseignant()).hasSize(1);
        assertThat(delAdmin()).hasSize(1);
    }

    @Test
    void lesDemandesDejaTraiteesOuPasEncoreOuvertesSontIgnorees() {
        demande(StatutDemande.REFUSEE, 10);
        demande(StatutDemande.ANNULEE, 10);
        demande(StatutDemande.EN_FILE, 10);

        assertThat(service.envoyerRappels()).isZero();
        assertThat(delEnseignant()).isEmpty();
        assertThat(delAdmin()).isEmpty();
    }

    private void demande(StatutDemande statut, int joursDepuisEnvoi) {
        DemandeEncadrement d = new DemandeEncadrement();
        d.setStage(stage);
        d.setEnseignant(enseignant);
        d.setOrdre(++ordre);
        d.setTour(1);
        d.setStatut(statut);
        d.setDateEnvoi(LocalDateTime.now().minusDays(joursDepuisEnvoi).minusMinutes(5));
        em.persist(d);
        em.flush();
    }

    private List<Notification> delEnseignant() {
        return notificationRepository.findByDestinataireIdOrderByDateCreationDesc(enseignant.getId());
    }

    private List<Notification> delAdmin() {
        return notificationRepository.findByDestinataireRoleOrderByDateCreationDesc(Role.ADMIN);
    }
}
