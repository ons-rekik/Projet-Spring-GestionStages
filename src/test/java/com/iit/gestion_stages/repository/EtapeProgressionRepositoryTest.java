package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutEtape;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class EtapeProgressionRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private EtapeProgressionRepository repository;

    @Test
    void uneEtapeCommenceAFaireNonValideeAZeroPourCent() {
        Stage stage = JeuDeDonnees.stage(em);
        EtapeProgression etape = JeuDeDonnees.etape(em, stage, "Analyse des besoins");
        em.flush();
        em.clear();

        EtapeProgression relue = repository.findById(etape.getId()).orElseThrow();
        assertThat(relue.getStatut()).isEqualTo(StatutEtape.A_FAIRE);
        assertThat(relue.isValidee()).isFalse();
        assertThat(relue.getProgression()).isZero();
    }

    @Test
    void neRetourneQueLesEtapesDuStageDemande() {
        Stage stage = JeuDeDonnees.stage(em);
        Stage autre = JeuDeDonnees.stage(em);
        JeuDeDonnees.etape(em, stage, "Analyse");
        JeuDeDonnees.etape(em, stage, "Conception");
        JeuDeDonnees.etape(em, autre, "Autre stage");
        em.flush();
        em.clear();

        assertThat(repository.findByStageId(stage.getId()))
                .extracting(EtapeProgression::getTitre)
                .containsExactlyInAnyOrder("Analyse", "Conception");
    }

    @Test
    void enregistreLeStatutLaValidationEtLaProgression() {
        Stage stage = JeuDeDonnees.stage(em);
        EtapeProgression etape = JeuDeDonnees.etape(em, stage, "Développement");
        em.flush();

        etape.setStatut(StatutEtape.TERMINEE);
        etape.setProgression(100);
        etape.setValidee(true);
        repository.saveAndFlush(etape);
        em.clear();

        EtapeProgression relue = repository.findById(etape.getId()).orElseThrow();
        assertThat(relue.getStatut()).isEqualTo(StatutEtape.TERMINEE);
        assertThat(relue.isValidee()).isTrue();
        assertThat(relue.getProgression()).isEqualTo(100);
    }

    @Test
    void refuseUneEtapeSansTitre() {
        Stage stage = JeuDeDonnees.stage(em);
        EtapeProgression etape = new EtapeProgression();
        etape.setTitre("  ");
        etape.setStage(stage);

        Throwable erreur = catchThrowable(() -> repository.saveAndFlush(etape));

        assertThat(JeuDeDonnees.contientCause(erreur, jakarta.validation.ConstraintViolationException.class))
                .as("une erreur de validation (titre obligatoire) est attendue")
                .isTrue();
    }

    @Test
    void refuseUneProgressionSuperieureA100() {
        Stage stage = JeuDeDonnees.stage(em);
        EtapeProgression etape = new EtapeProgression();
        etape.setTitre("Trop loin");
        etape.setProgression(150);
        etape.setStage(stage);

        Throwable erreur = catchThrowable(() -> repository.saveAndFlush(etape));

        // Refusée soit par la validation (@Max), soit par la contrainte CHECK de la base.
        assertThat(JeuDeDonnees.contientCause(erreur,
                jakarta.validation.ConstraintViolationException.class,
                org.hibernate.exception.ConstraintViolationException.class))
                .as("une progression de 150 doit être refusée")
                .isTrue();
    }
}