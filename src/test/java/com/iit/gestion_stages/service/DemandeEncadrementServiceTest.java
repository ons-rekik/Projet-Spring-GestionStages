package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.DemandeEncadrementDto;
import com.iit.gestion_stages.dto.ProposerEncadrantsDto;
import com.iit.gestion_stages.dto.ReponseDemandeDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Règles du workflow d'encadrement, testées sur une base H2 avec le vrai service. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class DemandeEncadrementServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private DemandeEncadrementRepository demandeRepository;
    @Autowired
    private StageRepository stageRepository;
    @Autowired
    private EnseignantRepository enseignantRepository;
    @Autowired
    private NotificationRepository notificationRepository;

    private DemandeEncadrementService service;
    private int compteur;

    @BeforeEach
    void creerLeService() {
        service = new DemandeEncadrementService(demandeRepository, stageRepository, enseignantRepository,
                new NotificationService(notificationRepository));
    }

    @Test
    void laPremiereDemandeEstEnAttenteEtLesSuivantesEnFile() {
        Stage stage = nouveauStage();
        Enseignant a = nouvelEnseignant();
        Enseignant b = nouvelEnseignant();
        Enseignant c = nouvelEnseignant();

        List<DemandeEncadrementDto> demandes = service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(b.getId(), a.getId(), c.getId()), null));

        assertThat(demandes).extracting(DemandeEncadrementDto::enseignantId)
                .containsExactly(b.getId(), a.getId(), c.getId());
        assertThat(demandes).extracting(DemandeEncadrementDto::statut)
                .containsExactly(StatutDemande.EN_ATTENTE, StatutDemande.EN_FILE, StatutDemande.EN_FILE);
        assertThat(demandes).extracting(DemandeEncadrementDto::tour).containsOnly(1);
    }

    @Test
    void unRefusFaitPasserLaDemandeAuSuivantEtLeDernierRefusPrevientLAdmin() {
        Stage stage = nouveauStage();
        Enseignant a = nouvelEnseignant();
        Enseignant b = nouvelEnseignant();
        List<DemandeEncadrementDto> demandes = service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId(), b.getId()), null));

        service.refuser(demandes.get(0).id(), new ReponseDemandeDto(a.getId(), "Charge de travail"));

        assertThat(demandeRepository.findById(demandes.get(1).id()).orElseThrow().getStatut())
                .isEqualTo(StatutDemande.EN_ATTENTE);

        service.refuser(demandes.get(1).id(), new ReponseDemandeDto(b.getId(), null));

        List<Notification> pourAdmin = notificationRepository.findByDestinataireRoleOrderByDateCreationDesc(Role.ADMIN);
        assertThat(pourAdmin).extracting(Notification::getType).contains(TypeNotification.ENCADREMENT_REFUSE);
    }

    @Test
    void parDefautUnEnseignantQuiAdejaRefuseNePeutPasEtreReproposeMaisAvecLOptionOui() {
        Stage stage = nouveauStage();
        Enseignant a = nouvelEnseignant();
        Enseignant b = nouvelEnseignant();
        List<DemandeEncadrementDto> tour1 = service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId(), b.getId()), null));
        service.refuser(tour1.get(0).id(), new ReponseDemandeDto(a.getId(), null));
        service.refuser(tour1.get(1).id(), new ReponseDemandeDto(b.getId(), null));
        Enseignant c = nouvelEnseignant();

        assertThatThrownBy(() -> service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId(), c.getId()), false)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("a déjà refusé");

        List<DemandeEncadrementDto> tour2 = service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId(), c.getId()), true));

        assertThat(tour2).extracting(DemandeEncadrementDto::tour).containsOnly(2);
        assertThat(tour2).extracting(DemandeEncadrementDto::enseignantId).containsExactly(a.getId(), c.getId());
        assertThat(tour2.get(0).statut()).isEqualTo(StatutDemande.EN_ATTENTE);
    }

    @Test
    void uneNouvellePropositionEstRefuseeTantQuUneDemandeEstEnCours() {
        Stage stage = nouveauStage();
        Enseignant a = nouvelEnseignant();
        Enseignant b = nouvelEnseignant();
        service.proposer(stage.getId(), new ProposerEncadrantsDto(List.of(a.getId(), b.getId()), null));

        assertThatThrownBy(() -> service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId(), b.getId()), true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("déjà en cours");
    }

    @Test
    void unSeulEnseignantNeSuffitQueSiOnReproposeUnEnseignantQuiAvaitRefuse() {
        Stage stage = nouveauStage();
        Enseignant a = nouvelEnseignant();
        Enseignant b = nouvelEnseignant();

        assertThatThrownBy(() -> service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId()), null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("au moins 2");

        List<DemandeEncadrementDto> tour1 = service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId(), b.getId()), null));
        service.refuser(tour1.get(0).id(), new ReponseDemandeDto(a.getId(), null));
        service.refuser(tour1.get(1).id(), new ReponseDemandeDto(b.getId(), null));

        List<DemandeEncadrementDto> tour2 = service.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId()), true));

        assertThat(tour2).hasSize(1);
        assertThat(tour2.get(0).statut()).isEqualTo(StatutDemande.EN_ATTENTE);
        assertThat(tour2.get(0).tour()).isEqualTo(2);
    }

    private Enseignant nouvelEnseignant() {
        int n = ++compteur;
        Enseignant e = new Enseignant();
        e.setNom("Nom" + n);
        e.setPrenom("Prenom" + n);
        e.setEmail("ens" + n + "@iit.tn");
        e.setMotDePasse("secret");
        em.persist(e);
        return e;
    }

    private Stage nouveauStage() {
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

        Stage stage = new Stage();
        stage.setSujet("Sujet " + n);
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        em.persist(stage);
        return stage;
    }
}
