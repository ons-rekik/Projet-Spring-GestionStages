package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Observation;
import com.iit.gestion_stages.entity.Stage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class ObservationRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private ObservationRepository repository;

    @Test
    void enregistreUneObservationAvecSonAuteurEtUneDateParDefaut() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant auteur = JeuDeDonnees.enseignant(em);
        Observation observation = JeuDeDonnees.observation(em, stage, auteur, "Très bon avancement");
        observation.setRecommandation("Soigner la documentation");
        em.flush();
        em.clear();

        Observation relue = repository.findById(observation.getId()).orElseThrow();
        assertThat(relue.getContenu()).isEqualTo("Très bon avancement");
        assertThat(relue.getRecommandation()).isEqualTo("Soigner la documentation");
        assertThat(relue.getDate()).isNotNull();
        assertThat(relue.getAuteur().getId()).isEqualTo(auteur.getId());
        assertThat(relue.getStage().getId()).isEqualTo(stage.getId());
    }

    @Test
    void accepteUneObservationSansAuteur() {
        Stage stage = JeuDeDonnees.stage(em);
        Observation observation = JeuDeDonnees.observation(em, stage, null, "Observation anonyme");
        em.flush();
        em.clear();

        assertThat(repository.findById(observation.getId()).orElseThrow().getAuteur()).isNull();
    }

    @Test
    void neRetourneQueLesObservationsDuStageDemande() {
        Stage stage = JeuDeDonnees.stage(em);
        Stage autre = JeuDeDonnees.stage(em);
        Enseignant auteur = JeuDeDonnees.enseignant(em);
        JeuDeDonnees.observation(em, stage, auteur, "Première");
        JeuDeDonnees.observation(em, stage, auteur, "Deuxième");
        JeuDeDonnees.observation(em, autre, auteur, "Autre stage");
        em.flush();
        em.clear();

        assertThat(repository.findByStageId(stage.getId()))
                .extracting(Observation::getContenu)
                .containsExactlyInAnyOrder("Première", "Deuxième");
    }

    @Test
    void enregistreUnContenuDe2000Caracteres() {
        Stage stage = JeuDeDonnees.stage(em);
        Observation observation = JeuDeDonnees.observation(em, stage, null, "y".repeat(2000));
        em.flush();
        em.clear();

        assertThat(repository.findById(observation.getId()).orElseThrow().getContenu()).hasSize(2000);
    }
}