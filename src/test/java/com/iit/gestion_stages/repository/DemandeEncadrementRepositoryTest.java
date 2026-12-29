package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class DemandeEncadrementRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private DemandeEncadrementRepository repository;

    @Test
    void persisteUneDemandeAvecSesValeursParDefaut() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant enseignant = JeuDeDonnees.enseignant(em);

        DemandeEncadrement demande = new DemandeEncadrement();
        demande.setStage(stage);
        demande.setEnseignant(enseignant);
        demande.setOrdre(1);
        repository.saveAndFlush(demande);
        em.clear();

        DemandeEncadrement relue = repository.findById(demande.getId()).orElseThrow();
        assertThat(relue.getTour()).isEqualTo(1);
        assertThat(relue.getOrdre()).isEqualTo(1);
        assertThat(relue.getStatut()).isEqualTo(StatutDemande.EN_FILE);
        assertThat(relue.getStage().getId()).isEqualTo(stage.getId());
        assertThat(relue.getEnseignant().getId()).isEqualTo(enseignant.getId());
        assertThat(relue.getDateReponse()).isNull();
        assertThat(relue.getMotifRefus()).isNull();
    }

    @Test
    void enregistreLaReponseEtLeMotifDeRefus() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant enseignant = JeuDeDonnees.enseignant(em);
        DemandeEncadrement demande = JeuDeDonnees.demande(em, stage, enseignant, 1, 1, StatutDemande.EN_ATTENTE);
        em.flush();

        demande.setStatut(StatutDemande.REFUSEE);
        demande.setMotifRefus("Charge de travail trop élevée");
        demande.setDateReponse(LocalDateTime.of(2027, 5, 11, 14, 30));
        repository.saveAndFlush(demande);
        em.clear();

        DemandeEncadrement relue = repository.findById(demande.getId()).orElseThrow();
        assertThat(relue.getStatut()).isEqualTo(StatutDemande.REFUSEE);
        assertThat(relue.getMotifRefus()).isEqualTo("Charge de travail trop élevée");
        assertThat(relue.getDateReponse()).isEqualTo(LocalDateTime.of(2027, 5, 11, 14, 30));
    }

    @Test
    void listeLesDemandesDUnStageParTourPuisParOrdre() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant e1 = JeuDeDonnees.enseignant(em);
        Enseignant e2 = JeuDeDonnees.enseignant(em);
        Enseignant e3 = JeuDeDonnees.enseignant(em);
        Enseignant e4 = JeuDeDonnees.enseignant(em);

        // Insertion volontairement dans le désordre.
        JeuDeDonnees.demande(em, stage, e4, 2, 2, StatutDemande.EN_FILE);
        JeuDeDonnees.demande(em, stage, e2, 1, 2, StatutDemande.REFUSEE);
        JeuDeDonnees.demande(em, stage, e3, 2, 1, StatutDemande.EN_ATTENTE);
        JeuDeDonnees.demande(em, stage, e1, 1, 1, StatutDemande.REFUSEE);
        em.flush();
        em.clear();

        List<DemandeEncadrement> demandes = repository.findByStageIdOrderByTourAscOrdreAsc(stage.getId());

        assertThat(demandes).extracting(DemandeEncadrement::getTour).containsExactly(1, 1, 2, 2);
        assertThat(demandes).extracting(DemandeEncadrement::getOrdre).containsExactly(1, 2, 1, 2);
        assertThat(demandes.get(0).getEnseignant().getId()).isEqualTo(e1.getId());
        assertThat(demandes.get(3).getEnseignant().getId()).isEqualTo(e4.getId());
    }

    @Test
    void retrouveLesDemandesEnAttenteDUnEnseignant() {
        Enseignant enseignant = JeuDeDonnees.enseignant(em);
        Stage stage1 = JeuDeDonnees.stage(em);
        Stage stage2 = JeuDeDonnees.stage(em);
        Stage stage3 = JeuDeDonnees.stage(em);

        JeuDeDonnees.demande(em, stage1, enseignant, 1, 1, StatutDemande.EN_ATTENTE);
        JeuDeDonnees.demande(em, stage2, enseignant, 1, 1, StatutDemande.EN_ATTENTE);
        JeuDeDonnees.demande(em, stage3, enseignant, 1, 1, StatutDemande.REFUSEE);
        em.flush();
        em.clear();

        List<DemandeEncadrement> enAttente = repository
                .findByEnseignantIdAndStatutOrderByDateEnvoiDesc(enseignant.getId(), StatutDemande.EN_ATTENTE);

        assertThat(enAttente).hasSize(2);
        assertThat(enAttente).allMatch(d -> d.getStatut() == StatutDemande.EN_ATTENTE);
    }

    @Test
    void retrouveLesDemandesDUnStageParListeDeStatuts() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant e1 = JeuDeDonnees.enseignant(em);
        Enseignant e2 = JeuDeDonnees.enseignant(em);
        JeuDeDonnees.demande(em, stage, e1, 1, 1, StatutDemande.REFUSEE);
        JeuDeDonnees.demande(em, stage, e2, 1, 2, StatutDemande.EN_ATTENTE);
        em.flush();
        em.clear();

        List<DemandeEncadrement> actives = repository.findByStageIdAndStatutIn(
                stage.getId(), List.of(StatutDemande.EN_FILE, StatutDemande.EN_ATTENTE));

        assertThat(actives).hasSize(1);
        assertThat(actives.get(0).getOrdre()).isEqualTo(2);
    }

    @Test
    void refuseDeuxDemandesAvecLeMemeStageTourEtOrdre() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant e1 = JeuDeDonnees.enseignant(em);
        Enseignant e2 = JeuDeDonnees.enseignant(em);
        JeuDeDonnees.demande(em, stage, e1, 1, 1, StatutDemande.EN_ATTENTE);
        em.flush();

        DemandeEncadrement doublon = new DemandeEncadrement();
        doublon.setStage(stage);
        doublon.setEnseignant(e2);
        doublon.setTour(1);
        doublon.setOrdre(1);

        assertThatThrownBy(() -> repository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void accepteLeMemeOrdreDansUnAutreTour() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant e1 = JeuDeDonnees.enseignant(em);
        Enseignant e2 = JeuDeDonnees.enseignant(em);
        JeuDeDonnees.demande(em, stage, e1, 1, 1, StatutDemande.REFUSEE);
        JeuDeDonnees.demande(em, stage, e2, 2, 1, StatutDemande.EN_ATTENTE);
        em.flush();

        assertThat(repository.findByStageIdOrderByTourAscOrdreAsc(stage.getId())).hasSize(2);
    }

    @Test
    void saitSiUnEnseignantADesDemandes() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant avecDemande = JeuDeDonnees.enseignant(em);
        Enseignant sansDemande = JeuDeDonnees.enseignant(em);
        JeuDeDonnees.demande(em, stage, avecDemande, 1, 1, StatutDemande.EN_ATTENTE);
        em.flush();

        assertThat(repository.existsByEnseignantId(avecDemande.getId())).isTrue();
        assertThat(repository.existsByEnseignantId(sansDemande.getId())).isFalse();
    }
}