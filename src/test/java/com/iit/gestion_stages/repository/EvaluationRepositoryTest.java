package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Evaluation;
import com.iit.gestion_stages.entity.Stage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class EvaluationRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private EvaluationRepository repository;

    @Test
    void retrouveLEvaluationDUnStage() {
        Stage stage = JeuDeDonnees.stage(em);
        em.persist(evaluation(stage, 15.5));
        em.flush();
        em.clear();

        assertThat(repository.findByStageId(stage.getId()))
                .hasValueSatisfying(e -> assertThat(e.getNote()).isEqualTo(15.5));
    }

    @Test
    void refuseUneNoteSuperieureAVingt() {
        Evaluation evaluation = evaluation(JeuDeDonnees.stage(em), 25);

        assertThatThrownBy(() -> {
            em.persist(evaluation);
            em.flush();
        }).matches(t -> JeuDeDonnees.contientCause(t, ConstraintViolationException.class));
    }

    @Test
    void refuseDeuxEvaluationsPourLeMemeStage() {
        Stage stage = JeuDeDonnees.stage(em);
        em.persist(evaluation(stage, 12));
        em.flush();

        assertThatThrownBy(() -> {
            em.persist(evaluation(stage, 14));
            em.flush();
        }).matches(t -> JeuDeDonnees.contientCause(t,
                org.hibernate.exception.ConstraintViolationException.class, SQLException.class));
    }

    @Test
    void supprimeLEvaluationAvecLeStage() {
        Stage stage = JeuDeDonnees.stage(em);
        Evaluation evaluation = evaluation(stage, 13);
        em.persist(evaluation);
        em.flush();
        em.clear();

        em.remove(em.find(Stage.class, stage.getId()));
        em.flush();
        em.clear();

        assertThat(em.find(Evaluation.class, evaluation.getId())).isNull();
    }

    private Evaluation evaluation(Stage stage, double note) {
        Evaluation e = new Evaluation();
        e.setStage(stage);
        e.setNote(note);
        return e;
    }
}