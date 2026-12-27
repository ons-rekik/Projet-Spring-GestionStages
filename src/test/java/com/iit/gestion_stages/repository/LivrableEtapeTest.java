package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class LivrableEtapeTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private LivrableRepository repository;

    @Test
    void rattacheUnLivrableAUneEtapeEtLeGardeSiLEtapeEstSupprimee() {
        Stage stage = JeuDeDonnees.stage(em);
        EtapeProgression etape = new EtapeProgression();
        etape.setTitre("Analyse");
        etape.setStage(stage);
        em.persist(etape);
        Livrable livrable = JeuDeDonnees.livrable(em, stage, "Rapport");
        livrable.setEtape(etape);
        em.flush();
        em.clear();

        assertThat(repository.findByEtapeId(etape.getId())).hasSize(1);
        em.clear();   // oublie le livrable chargé avant de supprimer l'étape

        em.remove(em.find(EtapeProgression.class, etape.getId()));
        em.flush();
        em.clear();

        assertThat(em.find(Livrable.class, livrable.getId()).getEtape()).isNull();
    }
}