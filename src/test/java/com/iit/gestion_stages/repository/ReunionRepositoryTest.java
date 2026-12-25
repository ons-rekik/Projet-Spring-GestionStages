package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Reunion;
import com.iit.gestion_stages.entity.Stage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class ReunionRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private ReunionRepository repository;

    @Test
    void classeLesReunionsDuStageDeLaPlusRecenteALaPlusAncienne() {
        Stage stage = JeuDeDonnees.stage(em);
        Stage autre = JeuDeDonnees.stage(em);
        LocalDateTime base = LocalDateTime.of(2027, 3, 1, 10, 0);
        JeuDeDonnees.reunion(em, stage, base);
        JeuDeDonnees.reunion(em, stage, base.plusDays(14));
        JeuDeDonnees.reunion(em, stage, base.plusDays(7));
        JeuDeDonnees.reunion(em, autre, base.plusDays(30));
        em.flush();
        em.clear();

        List<Reunion> reunions = repository.findByStageIdOrderByDateDesc(stage.getId());

        assertThat(reunions).extracting(Reunion::getDate)
                .containsExactly(base.plusDays(14), base.plusDays(7), base);
    }

    @Test
    void enregistreLeLieuEtUnCompteRenduDe2000Caracteres() {
        Stage stage = JeuDeDonnees.stage(em);
        Reunion reunion = JeuDeDonnees.reunion(em, stage, LocalDateTime.of(2027, 3, 1, 10, 0));
        reunion.setLieu("Salle B12");
        reunion.setCompteRendu("x".repeat(2000));
        em.flush();
        em.clear();

        Reunion relue = repository.findById(reunion.getId()).orElseThrow();
        assertThat(relue.getLieu()).isEqualTo("Salle B12");
        assertThat(relue.getCompteRendu()).hasSize(2000);
        assertThat(relue.getStage().getId()).isEqualTo(stage.getId());
    }

    @Test
    void neRetourneRienPourUnStageSansReunion() {
        Stage stage = JeuDeDonnees.stage(em);
        em.flush();

        assertThat(repository.findByStageIdOrderByDateDesc(stage.getId())).isEmpty();
    }
}