package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EntrepriseRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Règles du passage d'un stage à « soutenu » : soutenance planifiée, date passée, stage prêt. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class StageServiceSoutenuTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private StageRepository stageRepository;
    @Autowired private EtudiantRepository etudiantRepository;
    @Autowired private EnseignantRepository enseignantRepository;
    @Autowired private EntrepriseRepository entrepriseRepository;
    @Autowired private DemandeEncadrementRepository demandeRepository;
    @Autowired private SoutenanceRepository soutenanceRepository;
    @Autowired private NotificationRepository notificationRepository;

    private StageService service;
    private Etudiant etudiant;
    private Enseignant encadrant;
    private int compteur;

    @BeforeEach
    void preparer() {
        service = new StageService(stageRepository, etudiantRepository, enseignantRepository,
                entrepriseRepository, demandeRepository, soutenanceRepository,
                new NotificationService(notificationRepository));
        etudiant = new Etudiant();
        etudiant.setNom("Khelifi");
        etudiant.setPrenom("Yasmine");
        etudiant.setEmail("yasmine.khelifi@iit.tn");
        etudiant.setMotDePasse("secret");
        etudiant.setMatricule("M1");
        em.persist(etudiant);
        encadrant = new Enseignant();
        encadrant.setNom("Mansour");
        encadrant.setPrenom("Karim");
        encadrant.setEmail("karim@iit.tn");
        encadrant.setMotDePasse("secret");
        em.persist(encadrant);
    }

    @Test
    void sansSoutenancePlanifieeLeStageNePeutPasEtreMarqueSoutenu() {
        Stage stage = stage(StatutStage.TERMINE);

        assertThatThrownBy(() -> service.marquerSoutenu(stage.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Aucune soutenance n'est planifiée");
    }

    @Test
    void tantQueLaDateNEstPasPasseeOnNePeutPasMarquerSoutenu() {
        Stage stage = stage(StatutStage.TERMINE);
        soutenance(stage, LocalDateTime.now().plusDays(10));

        assertThatThrownBy(() -> service.marquerSoutenu(stage.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("pas encore eu lieu");
        assertThat(stageRepository.findById(stage.getId()).orElseThrow().getStatut()).isEqualTo(StatutStage.TERMINE);
    }

    @Test
    void apresLaDateLeStageDevientSoutenuEtLEtudiantEstPrevenu() {
        Stage stage = stage(StatutStage.TERMINE);
        soutenance(stage, LocalDateTime.now().minusHours(2));

        StageDto dto = service.marquerSoutenu(stage.getId());

        assertThat(dto.statut()).isEqualTo(StatutStage.SOUTENU);
        assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(etudiant.getId()))
                .extracting(n -> n.getType())
                .containsExactly(TypeNotification.STAGE_SOUTENU);
        assertThat(notificationRepository.findByDestinataireRoleOrderByDateCreationDesc(Role.ADMIN)).hasSize(1);
    }

    @Test
    void unStagePasEncorePretNePeutPasEtreSoutenuMemeAvecUneDatePassee() {
        Stage stage = stage(StatutStage.EN_COURS);
        soutenance(stage, LocalDateTime.now().minusDays(1));

        assertThatThrownBy(() -> service.marquerSoutenu(stage.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("prêt pour la soutenance");
    }

    private Stage stage(StatutStage statut) {
        int n = ++compteur;
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("TechCorp " + n);
        em.persist(entreprise);
        Stage s = new Stage();
        s.setSujet("Plateforme de réservation de rendez-vous médicaux");
        s.setEtudiant(etudiant);
        s.setEncadrant(encadrant);
        s.setEntreprise(entreprise);
        s.setStatut(statut);
        em.persist(s);
        return s;
    }

    private void soutenance(Stage stage, LocalDateTime date) {
        Soutenance so = new Soutenance();
        so.setStage(stage);
        so.setDateHeure(date);
        so.setSalle("B2");
        em.persist(so);
        em.flush();
    }
}
