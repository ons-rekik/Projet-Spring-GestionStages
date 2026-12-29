package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.entity.enums.StatutStage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class StageCascadeTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private DemandeEncadrementRepository demandeRepository;

    @Autowired
    private SoutenanceRepository soutenanceRepository;

    private DemandeEncadrement nouvelleDemande(Stage stage, Enseignant enseignant, int tour, int ordre) {
        DemandeEncadrement d = new DemandeEncadrement();
        d.setStage(stage);
        d.setEnseignant(enseignant);
        d.setTour(tour);
        d.setOrdre(ordre);
        d.setStatut(StatutDemande.EN_FILE);
        return d;
    }

    private Soutenance nouvelleSoutenance(Stage stage, Enseignant president, Enseignant rapporteur) {
        Soutenance s = new Soutenance();
        s.setStage(stage);
        s.setDateHeure(LocalDateTime.of(2027, 7, 5, 9, 0));
        s.setSalle("B12");
        s.setPresident(president);
        s.setRapporteur(rapporteur);
        return s;
    }

    @Test
    void supprimerUnStageSupprimeSesDemandesEtSaSoutenance() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant e1 = JeuDeDonnees.enseignant(em);
        Enseignant e2 = JeuDeDonnees.enseignant(em);
        Enseignant president = JeuDeDonnees.enseignant(em);
        Enseignant rapporteur = JeuDeDonnees.enseignant(em);

        stage.getDemandes().add(nouvelleDemande(stage, e1, 1, 1));
        stage.getDemandes().add(nouvelleDemande(stage, e2, 1, 2));
        stage.setSoutenance(nouvelleSoutenance(stage, president, rapporteur));
        em.flush();
        em.clear();

        Long stageId = stage.getId();
        assertThat(demandeRepository.findByStageIdOrderByTourAscOrdreAsc(stageId)).hasSize(2);
        assertThat(soutenanceRepository.findByStageId(stageId)).isPresent();

        Stage rechargee = stageRepository.findById(stageId).orElseThrow();
        assertThat(rechargee.getDemandes()).hasSize(2);
        assertThat(rechargee.getSoutenance()).isNotNull();

        stageRepository.delete(rechargee);
        em.flush();
        em.clear();

        assertThat(stageRepository.findById(stageId)).isEmpty();
        assertThat(demandeRepository.findByStageIdOrderByTourAscOrdreAsc(stageId)).isEmpty();
        assertThat(soutenanceRepository.findByStageId(stageId)).isEmpty();

        // Les enseignants, eux, ne sont jamais supprimés par cascade.
        assertThat(enseignantRepository.existsById(e1.getId())).isTrue();
        assertThat(enseignantRepository.existsById(e2.getId())).isTrue();
        assertThat(enseignantRepository.existsById(president.getId())).isTrue();
        assertThat(enseignantRepository.existsById(rapporteur.getId())).isTrue();
    }

    @Test
    void supprimerUnStageSansDemandeNiSoutenanceFonctionneToujours() {
        Stage stage = JeuDeDonnees.stage(em);
        em.flush();
        em.clear();

        Stage rechargee = stageRepository.findById(stage.getId()).orElseThrow();
        assertThat(rechargee.getDemandes()).isEmpty();
        assertThat(rechargee.getSoutenance()).isNull();

        stageRepository.delete(rechargee);
        em.flush();

        assertThat(stageRepository.findById(stage.getId())).isEmpty();
    }

    @Test
    void retirerLaSoutenanceDuStageLaSupprimeEnBase() {
        Stage stage = JeuDeDonnees.stage(em);
        stage.setSoutenance(nouvelleSoutenance(stage, null, null));
        em.flush();
        em.clear();

        Stage rechargee = stageRepository.findById(stage.getId()).orElseThrow();
        rechargee.setSoutenance(null);
        em.flush();
        em.clear();

        assertThat(soutenanceRepository.findByStageId(stage.getId())).isEmpty();
        assertThat(stageRepository.findById(stage.getId())).isPresent();
    }

    @Test
    void lesDemandesDuStageSontTrieesParTourPuisParOrdre() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant e1 = JeuDeDonnees.enseignant(em);
        Enseignant e2 = JeuDeDonnees.enseignant(em);
        Enseignant e3 = JeuDeDonnees.enseignant(em);

        stage.getDemandes().add(nouvelleDemande(stage, e3, 2, 1));
        stage.getDemandes().add(nouvelleDemande(stage, e2, 1, 2));
        stage.getDemandes().add(nouvelleDemande(stage, e1, 1, 1));
        em.flush();
        em.clear();

        Stage rechargee = stageRepository.findById(stage.getId()).orElseThrow();

        assertThat(rechargee.getDemandes())
                .extracting(d -> d.getEnseignant().getId())
                .containsExactly(e1.getId(), e2.getId(), e3.getId());
    }

    @Test
    void lenouveauStatutSouteneEstPersiste() {
        Stage stage = JeuDeDonnees.stage(em);
        stage.setStatut(StatutStage.SOUTENU);
        em.flush();
        em.clear();

        assertThat(stageRepository.findById(stage.getId()).orElseThrow().getStatut())
                .isEqualTo(StatutStage.SOUTENU);
        assertThat(stageRepository.countByStatut(StatutStage.SOUTENU)).isEqualTo(1);
    }
}