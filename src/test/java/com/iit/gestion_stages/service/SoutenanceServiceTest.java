package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.SoutenanceCreateDto;
import com.iit.gestion_stages.dto.SoutenanceDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.EnseignantRepository;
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
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Planification, conflits et annulation des soutenances, avec le vrai service sur une base H2. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class SoutenanceServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private SoutenanceRepository soutenanceRepository;
    @Autowired private StageRepository stageRepository;
    @Autowired private EnseignantRepository enseignantRepository;
    @Autowired private NotificationRepository notificationRepository;

    private SoutenanceService service;
    private Enseignant sami;
    private Enseignant ali;
    private Enseignant rim;
    private Enseignant karim;
    private Stage stage;
    private LocalDateTime date;
    private int compteur;

    @BeforeEach
    void preparer() {
        service = new SoutenanceService(soutenanceRepository, stageRepository, enseignantRepository,
                new NotificationService(notificationRepository));
        sami = enseignant();
        ali = enseignant();
        rim = enseignant();
        karim = enseignant();
        stage = stage(sami, StatutStage.EN_COURS);
        date = LocalDateTime.now().plusDays(30).truncatedTo(ChronoUnit.HOURS);
    }

    @Test
    void laPlanificationEnregistreLaSoutenanceEtPrevientLEtudiantEtLeJury() {
        SoutenanceDto dto = service.planifier(stage.getId(), demande(date, "B2", ali, rim));

        assertThat(dto.salle()).isEqualTo("B2");
        assertThat(dto.dureeMinutes()).isEqualTo(45);
        assertThat(dto.presidentId()).isEqualTo(ali.getId());
        assertThat(dto.rapporteurId()).isEqualTo(rim.getId());
        assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(stage.getEtudiant().getId()))
                .hasSize(1);
        for (Enseignant membre : new Enseignant[]{sami, ali, rim}) {
            assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(membre.getId()))
                    .hasSize(1);
        }
    }

    @Test
    void uneDateDansLePasseEstRefusee() {
        assertThatThrownBy(() -> service.planifier(stage.getId(), demande(LocalDateTime.now().minusDays(1), "B2", ali, rim)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("dans le futur");
    }

    @Test
    void leJuryDoitAvoirTroisEnseignantsDifferents() {
        assertThatThrownBy(() -> service.planifier(stage.getId(), demande(date, "B2", sami, rim)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("3 enseignants différents");
        assertThatThrownBy(() -> service.planifier(stage.getId(), demande(date, "B2", ali, ali)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("3 enseignants différents");
    }

    @Test
    void ilFautUnEncadrantEtUnStageEnCoursOuPret() {
        Stage sansEncadrant = stage(null, StatutStage.EN_COURS);
        Stage enAttente = stage(sami, StatutStage.EN_ATTENTE);

        assertThatThrownBy(() -> service.planifier(sansEncadrant.getId(), demande(date, "B2", ali, rim)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("pas encore d'encadrant");
        assertThatThrownBy(() -> service.planifier(enAttente.getId(), demande(date, "B2", ali, rim)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("en cours ou prêt");
    }

    @Test
    void uneSalleDejaOccupeeEstRefusee() {
        service.planifier(stage.getId(), demande(date, "B2", ali, rim));
        Stage autre = stage(karim, StatutStage.EN_COURS);
        Enseignant president = enseignant();
        Enseignant rapporteur = enseignant();

        assertThatThrownBy(() -> service.planifier(autre.getId(),
                demande(date.plusMinutes(15), "b2", president, rapporteur)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("salle b2 est déjà occupée");
    }

    @Test
    void unMembreDuJuryDejaPrisEstRefuse() {
        service.planifier(stage.getId(), demande(date, "B2", ali, rim));
        Stage autre = stage(karim, StatutStage.EN_COURS);
        Enseignant rapporteur = enseignant();

        // Ali est déjà président d'une soutenance au même créneau, dans une autre salle.
        assertThatThrownBy(() -> service.planifier(autre.getId(), demande(date, "C3", ali, rapporteur)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("participe déjà à une autre soutenance");
    }

    @Test
    void deuxSoutenancesConsecutivesSontAcceptees() {
        service.planifier(stage.getId(), demande(date, "B2", ali, rim));
        Stage autre = stage(karim, StatutStage.EN_COURS);

        SoutenanceDto suivante = service.planifier(autre.getId(), demande(date.plusMinutes(45), "B2", ali, rim));

        assertThat(suivante.dateHeure()).isEqualTo(date.plusMinutes(45));
    }

    @Test
    void replanifierModifieLaSoutenanceExistante() {
        service.planifier(stage.getId(), demande(date, "B2", ali, rim));

        service.planifier(stage.getId(), demande(date.plusDays(1), "C3", ali, rim));

        assertThat(soutenanceRepository.findAll()).hasSize(1);
        assertThat(service.obtenirParStage(stage.getId()).salle()).isEqualTo("C3");
    }

    @Test
    void annulerSupprimeVraimentLaSoutenanceMemeApresRechargement() {
        service.planifier(stage.getId(), demande(date, "B2", ali, rim));
        // On repart d'une session propre, comme lors d'une vraie requête : le stage est rechargé avec sa soutenance.
        em.flush();
        em.clear();

        service.annuler(stage.getId());
        em.flush();
        em.clear();

        assertThat(soutenanceRepository.findByStageId(stage.getId())).isEmpty();
        assertThatThrownBy(() -> service.obtenirParStage(stage.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void annulerPrevientLEtudiantEtLeJury() {
        service.planifier(stage.getId(), demande(date, "B2", ali, rim));

        service.annuler(stage.getId());

        // 1 notification de planification + 1 d'annulation pour chacun
        for (Long destinataire : new Long[]{stage.getEtudiant().getId(), sami.getId(), ali.getId(), rim.getId()}) {
            assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(destinataire))
                    .hasSize(2)
                    .anyMatch(n -> n.getMessage().contains("a été annulée"));
        }
        assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(karim.getId())).isEmpty();
    }

    @Test
    void onNAnnulePasLaSoutenanceDUnStageDejaSoutenuNiUneSoutenanceInexistante() {
        service.planifier(stage.getId(), demande(date, "B2", ali, rim));
        Stage charge = stageRepository.findById(stage.getId()).orElseThrow();
        charge.setStatut(StatutStage.SOUTENU);
        stageRepository.saveAndFlush(charge);

        assertThatThrownBy(() -> service.annuler(stage.getId()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("déjà soutenu");
        assertThatThrownBy(() -> service.annuler(999_999L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- Données de test ----------

    private SoutenanceCreateDto demande(LocalDateTime quand, String salle, Enseignant president, Enseignant rapporteur) {
        return new SoutenanceCreateDto(quand, null, salle, president.getId(), rapporteur.getId());
    }

    private Enseignant enseignant() {
        int n = ++compteur;
        Enseignant e = new Enseignant();
        e.setNom("Ens" + n);
        e.setPrenom("Prenom" + n);
        e.setEmail("ens" + n + "@iit.tn");
        e.setMotDePasse("secret");
        em.persist(e);
        return e;
    }

    private Stage stage(Enseignant encadrant, StatutStage statut) {
        int n = ++compteur;
        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Etu" + n);
        etudiant.setPrenom("Prenom" + n);
        etudiant.setEmail("etu" + n + "@iit.tn");
        etudiant.setMotDePasse("secret");
        etudiant.setMatricule("M" + n);
        em.persist(etudiant);

        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Entreprise " + n);
        em.persist(entreprise);

        Stage s = new Stage();
        s.setSujet("Sujet " + n);
        s.setEtudiant(etudiant);
        s.setEncadrant(encadrant);
        s.setEntreprise(entreprise);
        s.setStatut(statut);
        em.persist(s);
        return s;
    }
}
