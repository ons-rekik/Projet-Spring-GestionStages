package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Livrable;
import com.iit.gestion_stages.entity.Stage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class LivrableRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private LivrableRepository repository;

    @Test
    void enregistreUnLivrableAvecSonLienEtUneDateDeDepot() {
        Stage stage = JeuDeDonnees.stage(em);
        Livrable livrable = JeuDeDonnees.livrable(em, stage, "Rapport de stage");
        em.flush();
        em.clear();

        Livrable relu = repository.findById(livrable.getId()).orElseThrow();
        assertThat(relu.getTitre()).isEqualTo("Rapport de stage");
        assertThat(relu.getLien()).isEqualTo("https://exemple.tn/Rapport-de-stage");
        assertThat(relu.getDateDepot()).isNotNull();
        assertThat(relu.getStage().getId()).isEqualTo(stage.getId());
    }

    @Test
    void neRetourneQueLesLivrablesDuStageDemande() {
        Stage stage = JeuDeDonnees.stage(em);
        Stage autre = JeuDeDonnees.stage(em);
        JeuDeDonnees.livrable(em, stage, "Rapport");
        JeuDeDonnees.livrable(em, stage, "Code source");
        JeuDeDonnees.livrable(em, autre, "Autre stage");
        em.flush();
        em.clear();

        assertThat(repository.findByStageId(stage.getId()))
                .extracting(Livrable::getTitre)
                .containsExactlyInAnyOrder("Rapport", "Code source");
    }

    @Test
    void refuseUnLivrableSansTitre() {
        Stage stage = JeuDeDonnees.stage(em);
        Livrable livrable = new Livrable();
        livrable.setTitre("");
        livrable.setLien("https://exemple.tn/x");
        livrable.setStage(stage);

        Throwable erreur = catchThrowable(() -> repository.saveAndFlush(livrable));

        assertThat(JeuDeDonnees.contientCause(erreur, jakarta.validation.ConstraintViolationException.class))
                .as("une erreur de validation (titre obligatoire) est attendue")
                .isTrue();
    }
}