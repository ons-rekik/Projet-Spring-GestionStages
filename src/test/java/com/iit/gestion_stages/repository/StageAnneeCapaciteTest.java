package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class StageAnneeCapaciteTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private StageRepository repository;

    @Test
    void compteLesStagesDUnEncadrantSelonLeurStatut() {
        Enseignant encadrant = JeuDeDonnees.enseignant(em);
        stage(encadrant, StatutStage.EN_COURS);
        stage(encadrant, StatutStage.TERMINE);
        stage(encadrant, StatutStage.VALIDE);
        em.flush();

        assertThat(repository.countByEncadrantIdAndStatutIn(encadrant.getId(),
                List.of(StatutStage.EN_COURS, StatutStage.TERMINE))).isEqualTo(2);
    }

    @Test
    void retrouveLesStagesDUneAnneeUniversitaire() {
        Stage stage = JeuDeDonnees.stage(em);
        stage.setAnneeUniversitaire("2026/2027");
        JeuDeDonnees.stage(em).setAnneeUniversitaire("2025/2026");
        em.flush();

        assertThat(repository.findByAnneeUniversitaire("2026/2027")).containsExactly(stage);
    }

    @Test
    void refuseUneCapaciteSuperieureADix() {
        Enseignant enseignant = JeuDeDonnees.enseignant(em);

        assertThatThrownBy(() -> {
            enseignant.setCapaciteMax(11);
            em.flush();
        }).matches(t -> JeuDeDonnees.contientCause(t, ConstraintViolationException.class));
    }

    private void stage(Enseignant encadrant, StatutStage statut) {
        Stage s = JeuDeDonnees.stage(em);
        s.setEncadrant(encadrant);
        s.setStatut(statut);
    }
}