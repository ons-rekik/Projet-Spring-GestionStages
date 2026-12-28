package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.EvaluationCreateDto;
import com.iit.gestion_stages.dto.EvaluationDto;
import com.iit.gestion_stages.dto.MessageDto;
import com.iit.gestion_stages.dto.MessagesNonLusDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.EvaluationRepository;
import com.iit.gestion_stages.repository.MessageRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Évaluation finale (F1) et messagerie étudiant / encadrant (F10). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class EvaluationEtMessageTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private EvaluationRepository evaluationRepository;
    @Autowired private MessageRepository messageRepository;
    @Autowired private StageRepository stageRepository;
    @Autowired private NotificationRepository notificationRepository;

    private EvaluationService evaluations;
    private MessageService messages;
    private int compteur;

    @BeforeEach
    void preparer() {
        NotificationService notifications = new NotificationService(notificationRepository);
        evaluations = new EvaluationService(evaluationRepository, stageRepository, notifications);
        messages = new MessageService(messageRepository, stageRepository, notifications);
    }

    // ---------- F1 : évaluation ----------

    @Test
    void evaluerUnStageSoutenuLeValideEtPrevientLEtudiant() {
        Stage stage = stage(StatutStage.SOUTENU, true);

        EvaluationDto dto = evaluations.enregistrer(stage.getId(), new EvaluationCreateDto(15.5, "  Très bon travail  "));

        assertThat(dto.note()).isEqualTo(15.5);
        assertThat(dto.appreciation()).isEqualTo("Très bon travail");
        assertThat(stageRepository.findById(stage.getId()).orElseThrow().getStatut()).isEqualTo(StatutStage.VALIDE);
        List<Notification> notifs = notificationRepository
                .findByDestinataireIdOrderByDateCreationDesc(stage.getEtudiant().getId());
        assertThat(notifs).extracting(Notification::getType).contains(TypeNotification.STAGE_VALIDE);
        assertThat(notifs.get(0).getMessage()).contains("15,50/20");
    }

    @Test
    void seulUnStageSoutenuPeutEtreEvalue() {
        Stage enCours = stage(StatutStage.EN_COURS, true);
        Stage termine = stage(StatutStage.TERMINE, true);

        assertThatThrownBy(() -> evaluations.enregistrer(enCours.getId(), new EvaluationCreateDto(12.0, null)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Seul un stage soutenu");
        assertThatThrownBy(() -> evaluations.enregistrer(termine.getId(), new EvaluationCreateDto(12.0, null)))
                .isInstanceOf(BusinessException.class);
        assertThat(evaluationRepository.findAll()).isEmpty();
    }

    @Test
    void uneEvaluationExistanteSeCorrigeSansChangerLeStatutNiRenotifier() {
        Stage stage = stage(StatutStage.SOUTENU, true);
        evaluations.enregistrer(stage.getId(), new EvaluationCreateDto(10.0, "Moyen"));

        EvaluationDto corrigee = evaluations.enregistrer(stage.getId(), new EvaluationCreateDto(11.256, "   "));

        assertThat(corrigee.note()).isEqualTo(11.26);
        assertThat(corrigee.appreciation()).isNull();
        assertThat(evaluationRepository.findAll()).hasSize(1);
        assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(stage.getEtudiant().getId()))
                .filteredOn(n -> n.getType() == TypeNotification.STAGE_VALIDE).hasSize(1);
    }

    @Test
    void sansEvaluationOnObtientUneErreur404() {
        Stage stage = stage(StatutStage.SOUTENU, true);

        assertThatThrownBy(() -> evaluations.obtenir(stage.getId())).isInstanceOf(ResourceNotFoundException.class);
        assertThat(evaluations.enregistrer(stage.getId(), new EvaluationCreateDto(0.0, null)).note()).isZero();
        assertThat(evaluations.obtenir(stage.getId()).note()).isZero();
    }

    // ---------- F10 : messagerie ----------

    @Test
    void lEtudiantEtSonEncadrantEchangentDansLOrdre() {
        Stage stage = stage(StatutStage.EN_COURS, true);

        messages.envoyer(stage.getId(), stage.getEtudiant().getId(), Role.ETUDIANT, "  Bonjour monsieur  ");
        messages.envoyer(stage.getId(), stage.getEncadrant().getId(), Role.ENSEIGNANT, "Bonjour, où en êtes-vous ?");

        List<MessageDto> liste = messages.lister(stage.getId());
        assertThat(liste).extracting(MessageDto::contenu).containsExactly("Bonjour monsieur", "Bonjour, où en êtes-vous ?");
        assertThat(liste.get(0).auteurRole()).isEqualTo(Role.ETUDIANT);
        assertThat(liste.get(1).auteurNom()).isEqualTo(stage.getEncadrant().getPrenom() + " " + stage.getEncadrant().getNom());
    }

    @Test
    void sansEncadrantLaMessagerieEstIndisponible() {
        Stage stage = stage(StatutStage.EN_ATTENTE, false);

        assertThatThrownBy(() -> messages.envoyer(stage.getId(), stage.getEtudiant().getId(), Role.ETUDIANT, "Bonjour"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("pas encore d'encadrant");
    }

    @Test
    void personneDAutreNiLAdminNePeutEcrire() {
        Stage stage = stage(StatutStage.EN_COURS, true);
        Stage autre = stage(StatutStage.EN_COURS, true);

        assertThatThrownBy(() -> messages.envoyer(stage.getId(), autre.getEtudiant().getId(), Role.ETUDIANT, "Intrus"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> messages.envoyer(stage.getId(), autre.getEncadrant().getId(), Role.ENSEIGNANT, "Intrus"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> messages.envoyer(stage.getId(), 0L, Role.ADMIN, "Admin"))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(messageRepository.findAll()).isEmpty();
    }

    @Test
    void lesNonLusSontComptesParDestinataireEtPassentALuALOuverture() {
        Stage stage = stage(StatutStage.EN_COURS, true);
        Long etudiantId = stage.getEtudiant().getId();
        Long encadrantId = stage.getEncadrant().getId();
        messages.envoyer(stage.getId(), etudiantId, Role.ETUDIANT, "Message 1");
        messages.envoyer(stage.getId(), etudiantId, Role.ETUDIANT, "Message 2");
        messages.envoyer(stage.getId(), encadrantId, Role.ENSEIGNANT, "Réponse");

        MessagesNonLusDto pourEncadrant = messages.nonLus(encadrantId, Role.ENSEIGNANT);
        MessagesNonLusDto pourEtudiant = messages.nonLus(etudiantId, Role.ETUDIANT);
        assertThat(pourEncadrant.total()).isEqualTo(2);
        assertThat(pourEncadrant.parStage()).containsEntry(stage.getId(), 2L);
        assertThat(pourEtudiant.total()).isEqualTo(1);
        assertThat(messages.nonLus(0L, Role.ADMIN).total()).isZero();

        messages.marquerLus(stage.getId(), Role.ENSEIGNANT);

        assertThat(messages.nonLus(encadrantId, Role.ENSEIGNANT).total()).isZero();
        assertThat(messages.nonLus(etudiantId, Role.ETUDIANT).total()).isEqualTo(1);
    }

    @Test
    void uneSeuleNotificationTantQueLeDestinataireNAPasLu() {
        Stage stage = stage(StatutStage.EN_COURS, true);
        Long etudiantId = stage.getEtudiant().getId();
        Long encadrantId = stage.getEncadrant().getId();

        messages.envoyer(stage.getId(), etudiantId, Role.ETUDIANT, "Un");
        messages.envoyer(stage.getId(), etudiantId, Role.ETUDIANT, "Deux");
        messages.envoyer(stage.getId(), etudiantId, Role.ETUDIANT, "Trois");

        assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(encadrantId))
                .filteredOn(n -> n.getType() == TypeNotification.NOUVEAU_MESSAGE).hasSize(1);

        messages.marquerLus(stage.getId(), Role.ENSEIGNANT);
        messages.envoyer(stage.getId(), etudiantId, Role.ETUDIANT, "Quatre");

        assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(encadrantId))
                .filteredOn(n -> n.getType() == TypeNotification.NOUVEAU_MESSAGE).hasSize(2);
    }

    // ---------- Données ----------

    private Stage stage(StatutStage statut, boolean avecEncadrant) {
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
        stage.setStatut(statut);
        if (avecEncadrant) {
            Enseignant e = new Enseignant();
            e.setNom("Ens" + n);
            e.setPrenom("Prof" + n);
            e.setEmail("ens" + n + "@iit.tn");
            e.setMotDePasse("secret");
            em.persist(e);
            stage.setEncadrant(e);
        }
        em.persist(stage);
        return stage;
    }
}
