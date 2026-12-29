package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class NotificationRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private NotificationRepository repository;

    private Notification notification(TypeNotification type, Long destinataireId, Role role,
                                      boolean lue, LocalDateTime date) {
        Notification n = new Notification();
        n.setType(type);
        n.setMessage("Message " + type);
        n.setDestinataireId(destinataireId);
        n.setDestinataireRole(role);
        n.setStageId(1L);
        n.setLue(lue);
        n.setDateCreation(date);
        return repository.save(n);
    }

    @Test
    void persisteUneNotificationAvecSesValeursParDefaut() {
        Notification n = new Notification();
        n.setType(TypeNotification.DEMANDE_ENCADREMENT);
        n.setMessage("Nouvelle demande d'encadrement");
        n.setDestinataireId(7L);
        repository.saveAndFlush(n);
        em.clear();

        Notification relue = repository.findById(n.getId()).orElseThrow();
        assertThat(relue.isLue()).isFalse();
        assertThat(relue.getDateCreation()).isNotNull();
        assertThat(relue.getType()).isEqualTo(TypeNotification.DEMANDE_ENCADREMENT);
        assertThat(relue.getDestinataireId()).isEqualTo(7L);
        assertThat(relue.getDestinataireRole()).isNull();
    }

    @Test
    void listeLesNotificationsDUnePersonneDeLaPlusRecenteALaPlusAncienne() {
        LocalDateTime base = LocalDateTime.of(2027, 6, 1, 10, 0);
        notification(TypeNotification.ETAPE_VALIDEE, 5L, null, false, base);
        notification(TypeNotification.CORRECTION_DEMANDEE, 5L, null, false, base.plusDays(2));
        notification(TypeNotification.SOUTENANCE_PLANIFIEE, 5L, null, false, base.plusDays(1));
        notification(TypeNotification.ETAPE_VALIDEE, 6L, null, false, base.plusDays(3));
        em.flush();
        em.clear();

        List<Notification> liste = repository.findByDestinataireIdOrderByDateCreationDesc(5L);

        assertThat(liste).extracting(Notification::getType).containsExactly(
                TypeNotification.CORRECTION_DEMANDEE,
                TypeNotification.SOUTENANCE_PLANIFIEE,
                TypeNotification.ETAPE_VALIDEE);
    }

    @Test
    void listeLesNotificationsDUnRole() {
        LocalDateTime base = LocalDateTime.of(2027, 6, 1, 10, 0);
        notification(TypeNotification.ENCADREMENT_REFUSE, null, Role.ADMIN, false, base);
        notification(TypeNotification.STAGE_PRET_SOUTENANCE, null, Role.ADMIN, false, base.plusHours(1));
        notification(TypeNotification.DEMANDE_ENCADREMENT, 9L, null, false, base);
        em.flush();
        em.clear();

        List<Notification> admin = repository.findByDestinataireRoleOrderByDateCreationDesc(Role.ADMIN);

        assertThat(admin).hasSize(2);
        assertThat(admin.get(0).getType()).isEqualTo(TypeNotification.STAGE_PRET_SOUTENANCE);
        assertThat(admin.get(1).getType()).isEqualTo(TypeNotification.ENCADREMENT_REFUSE);
    }

    @Test
    void compteLesNotificationsNonLuesParPersonneEtParRole() {
        LocalDateTime date = LocalDateTime.of(2027, 6, 1, 10, 0);
        notification(TypeNotification.ETAPE_VALIDEE, 5L, null, false, date);
        notification(TypeNotification.CORRECTION_DEMANDEE, 5L, null, false, date);
        notification(TypeNotification.SOUTENANCE_PROCHE, 5L, null, true, date);
        notification(TypeNotification.ENCADREMENT_REFUSE, null, Role.ADMIN, false, date);
        notification(TypeNotification.STAGE_SOUTENU, null, Role.ADMIN, true, date);
        em.flush();
        em.clear();

        assertThat(repository.countByDestinataireIdAndLueFalse(5L)).isEqualTo(2);
        assertThat(repository.countByDestinataireIdAndLueFalse(99L)).isZero();
        assertThat(repository.countByDestinataireRoleAndLueFalse(Role.ADMIN)).isEqualTo(1);
    }

    @Test
    void marquerCommeLueFaitBaisserLeCompteur() {
        Notification n = notification(TypeNotification.ETAPE_VALIDEE, 5L, null, false,
                LocalDateTime.of(2027, 6, 1, 10, 0));
        em.flush();
        assertThat(repository.countByDestinataireIdAndLueFalse(5L)).isEqualTo(1);

        n.setLue(true);
        repository.saveAndFlush(n);

        assertThat(repository.countByDestinataireIdAndLueFalse(5L)).isZero();
    }
}