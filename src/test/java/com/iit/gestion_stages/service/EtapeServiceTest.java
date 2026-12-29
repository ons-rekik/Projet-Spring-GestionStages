package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.AvancementDto;
import com.iit.gestion_stages.dto.CorrectionDto;
import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.Observation;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutEtape;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.entity.Livrable;
import com.iit.gestion_stages.repository.EtapeProgressionRepository;
import com.iit.gestion_stages.repository.LivrableRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import com.iit.gestion_stages.repository.ObservationRepository;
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

/** Cycle de vie d'une étape : avancement par l'étudiant, validation ou correction par l'encadrant. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class EtapeServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private EtapeProgressionRepository etapeRepository;
    @Autowired private StageRepository stageRepository;
    @Autowired private ObservationRepository observationRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private LivrableRepository livrableRepository;

    private EtapeService service;
    private Etudiant etudiant;
    private Enseignant encadrant;
    private Stage stage;
    private int compteur;

    @BeforeEach
    void preparer() {
        service = new EtapeService(etapeRepository, stageRepository, observationRepository,
                new NotificationService(notificationRepository), livrableRepository);
        etudiant = etudiant();
        encadrant = enseignant();
        stage = stage(encadrant);
    }

    @Test
    void lEtudiantDeclareSonAvancement() {
        EtapeProgression etape = etape(StatutEtape.A_FAIRE);

        EtapeDto dto = service.declarerAvancement(etape.getId(), new AvancementDto(StatutEtape.EN_COURS));

        assertThat(dto.statut()).isEqualTo(StatutEtape.EN_COURS);
        assertThat(dto.validee()).isFalse();
    }

    @Test
    void uneEtapeNePeutPasEtreTermineeSansLivrable() {
        EtapeProgression etape = etape(StatutEtape.EN_COURS);

        assertThatThrownBy(() -> service.declarerAvancement(etape.getId(), new AvancementDto(StatutEtape.TERMINEE)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("au moins un livrable");
        assertThat(etapeRepository.findById(etape.getId()).orElseThrow().getStatut()).isEqualTo(StatutEtape.EN_COURS);
    }

    @Test
    void avecUnLivrableLEtapePeutEtreDeclareeTerminee() {
        EtapeProgression etape = etape(StatutEtape.EN_COURS);
        Livrable livrable = new Livrable();
        livrable.setStage(stage);
        livrable.setTitre("Rapport v1");
        livrable.setLien("https://github.com/lina/projet");
        livrable.setEtape(etape);
        em.persist(livrable);

        EtapeDto dto = service.declarerAvancement(etape.getId(), new AvancementDto(StatutEtape.TERMINEE));

        assertThat(dto.statut()).isEqualTo(StatutEtape.TERMINEE);
    }

    @Test
    void leLivrableDUneAutreEtapeNeSuffitPas() {
        EtapeProgression analyse = etape(StatutEtape.EN_COURS);
        EtapeProgression conception = etape(StatutEtape.EN_COURS);
        Livrable livrable = new Livrable();
        livrable.setStage(stage);
        livrable.setTitre("Rapport d'analyse");
        livrable.setLien("https://github.com/lina/analyse");
        livrable.setEtape(analyse);
        em.persist(livrable);

        assertThatThrownBy(() -> service.declarerAvancement(conception.getId(), new AvancementDto(StatutEtape.TERMINEE)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("pour cette étape");
        assertThat(service.declarerAvancement(analyse.getId(), new AvancementDto(StatutEtape.TERMINEE)).statut())
                .isEqualTo(StatutEtape.TERMINEE);
    }

    @Test
    void unAncienLivrableSansEtapeNeComptePas() {
        EtapeProgression etape = etape(StatutEtape.EN_COURS);
        Livrable ancien = new Livrable();
        ancien.setStage(stage);
        ancien.setTitre("Ancien rapport");
        ancien.setLien("https://github.com/lina/ancien");
        em.persist(ancien);

        assertThatThrownBy(() -> service.declarerAvancement(etape.getId(), new AvancementDto(StatutEtape.TERMINEE)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void lEtudiantNePeutPasValiderLuiMeme() {
        EtapeProgression etape = etape(StatutEtape.TERMINEE);

        assertThatThrownBy(() -> service.declarerAvancement(etape.getId(), new AvancementDto(StatutEtape.VALIDEE)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Seul l'enseignant encadrant");
    }

    @Test
    void laValidationVerrouilleLEtapeEtPrevientLEtudiant() {
        EtapeProgression etape = etape(StatutEtape.TERMINEE);

        EtapeDto dto = service.valider(etape.getId());

        assertThat(dto.validee()).isTrue();
        assertThat(dto.statut()).isEqualTo(StatutEtape.VALIDEE);
        assertThatThrownBy(() -> service.declarerAvancement(etape.getId(), new AvancementDto(StatutEtape.EN_COURS)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("déjà validée");
        assertThatThrownBy(() -> service.valider(etape.getId())).isInstanceOf(BusinessException.class);

        List<Notification> recues = notificationRepository.findByDestinataireIdOrderByDateCreationDesc(etudiant.getId());
        assertThat(recues).hasSize(1);
        assertThat(recues.get(0).getType()).isEqualTo(TypeNotification.ETAPE_VALIDEE);
    }

    @Test
    void seuleUneEtapeTermineePeutEtreValidee() {
        EtapeProgression enCours = etape(StatutEtape.EN_COURS);

        assertThatThrownBy(() -> service.valider(enCours.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Seule une étape terminée");
    }

    @Test
    void uneCorrectionRenvoieLEtapeEnCoursEtEnregistreLeMessage() {
        EtapeProgression etape = etape(StatutEtape.TERMINEE);

        EtapeDto dto = service.demanderCorrection(etape.getId(),
                new CorrectionDto("  Le diagramme de classes est incomplet.  "));

        assertThat(dto.statut()).isEqualTo(StatutEtape.EN_COURS);
        assertThat(dto.validee()).isFalse();

        List<Observation> observations = observationRepository.findByStageId(stage.getId());
        assertThat(observations).hasSize(1);
        assertThat(observations.get(0).getContenu()).contains("à corriger");
        assertThat(observations.get(0).getRecommandation()).isEqualTo("Le diagramme de classes est incomplet.");
        assertThat(observations.get(0).getAuteur().getId()).isEqualTo(encadrant.getId());

        List<Notification> recues = notificationRepository.findByDestinataireIdOrderByDateCreationDesc(etudiant.getId());
        assertThat(recues).hasSize(1);
        assertThat(recues.get(0).getType()).isEqualTo(TypeNotification.CORRECTION_DEMANDEE);
        assertThat(recues.get(0).getMessage()).contains("Le diagramme de classes est incomplet.");
    }

    @Test
    void onNePeutPasCorrigerUneEtapeValideeOuNonTerminee() {
        EtapeProgression validee = etape(StatutEtape.TERMINEE);
        service.valider(validee.getId());
        EtapeProgression enCours = etape(StatutEtape.EN_COURS);

        assertThatThrownBy(() -> service.demanderCorrection(validee.getId(), new CorrectionDto("À revoir")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("déjà validée");
        assertThatThrownBy(() -> service.demanderCorrection(enCours.getId(), new CorrectionDto("À revoir")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Seule une étape terminée");
        assertThat(observationRepository.findByStageId(stage.getId())).isEmpty();
    }

    @Test
    void sansEncadrantUneCorrectionEstImpossible() {
        Stage sansEncadrant = stage(null);
        EtapeProgression etape = etapeDe(sansEncadrant, StatutEtape.TERMINEE);

        assertThatThrownBy(() -> service.demanderCorrection(etape.getId(), new CorrectionDto("À revoir")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("pas d'encadrant");
    }

    // ---------- Données de test ----------

    private Etudiant etudiant() {
        int n = ++compteur;
        Etudiant e = new Etudiant();
        e.setNom("Etu" + n);
        e.setPrenom("Prenom" + n);
        e.setEmail("etu" + n + "@iit.tn");
        e.setMotDePasse("secret");
        e.setMatricule("M" + n);
        em.persist(e);
        return e;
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

    private Stage stage(Enseignant leEncadrant) {
        int n = ++compteur;
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Entreprise " + n);
        em.persist(entreprise);

        Stage s = new Stage();
        s.setSujet("Sujet " + n);
        s.setEtudiant(leEncadrant == null ? etudiant() : etudiant);
        s.setEncadrant(leEncadrant);
        s.setEntreprise(entreprise);
        em.persist(s);
        return s;
    }

    private EtapeProgression etape(StatutEtape statut) {
        return etapeDe(stage, statut);
    }

    private EtapeProgression etapeDe(Stage leStage, StatutEtape statut) {
        EtapeProgression e = new EtapeProgression();
        e.setTitre("Développement");
        e.setStatut(statut);
        e.setStage(leStage);
        em.persist(e);
        return e;
    }
}
