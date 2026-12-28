package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Historique;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class HistoriqueRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private HistoriqueRepository repository;

    @Test
    void listeLeJournalDuPlusRecentAuPlusAncienEtParStage() {
        action("ancienne", 1L, 1);
        action("recente", 2L, 3);
        action("moyenne", 1L, 2);
        em.flush();
        em.clear();

        assertThat(repository.findAllByOrderByDateDesc())
                .extracting(Historique::getDescription)
                .containsExactly("recente", "moyenne", "ancienne");
        assertThat(repository.findByStageIdOrderByDateDesc(1L))
                .extracting(Historique::getDescription)
                .containsExactly("moyenne", "ancienne");
    }

    private void action(String description, Long stageId, int jour) {
        Historique h = new Historique();
        h.setAction("TEST");
        h.setStageId(stageId);
        h.setDescription(description);
        h.setDate(LocalDateTime.of(2027, 3, jour, 9, 0));
        em.persist(h);
    }
}