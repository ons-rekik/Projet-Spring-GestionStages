package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Message;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class MessageRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private MessageRepository repository;

    @Test
    void listeLesMessagesDuPlusAncienAuPlusRecent() {
        Stage stage = JeuDeDonnees.stage(em);
        message(stage, Role.ENSEIGNANT, "second", 10);
        message(stage, Role.ETUDIANT, "premier", 9);
        em.flush();
        em.clear();

        assertThat(repository.findByStageIdOrderByDateEnvoiAsc(stage.getId()))
                .extracting(Message::getContenu)
                .containsExactly("premier", "second");
    }

    @Test
    void compteLesMessagesNonLusRecusParLEtudiant() {
        Stage stage = JeuDeDonnees.stage(em);
        message(stage, Role.ENSEIGNANT, "non lu", 9);
        message(stage, Role.ENSEIGNANT, "lu", 10).setLu(true);
        message(stage, Role.ETUDIANT, "le mien", 11);
        em.flush();

        assertThat(repository.countByStageIdAndLuFalseAndAuteurRoleNot(stage.getId(), Role.ETUDIANT))
                .isEqualTo(1);
    }

    @Test
    void supprimeLesMessagesAvecLeStage() {
        Stage stage = JeuDeDonnees.stage(em);
        Message message = message(stage, Role.ETUDIANT, "bonjour", 9);
        em.flush();
        em.clear();

        em.remove(em.find(Stage.class, stage.getId()));
        em.flush();
        em.clear();

        assertThat(em.find(Message.class, message.getId())).isNull();
    }

    private Message message(Stage stage, Role role, String contenu, int heure) {
        Message m = new Message();
        m.setStage(stage);
        m.setAuteurRole(role);
        m.setContenu(contenu);
        m.setDateEnvoi(LocalDateTime.of(2027, 2, 1, heure, 0));
        em.persist(m);
        return m;
    }
}