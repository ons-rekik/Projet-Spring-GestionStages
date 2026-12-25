package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Livrable;
import com.iit.gestion_stages.entity.Observation;
import com.iit.gestion_stages.entity.Reunion;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class StageRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private ReunionRepository reunionRepository;

    @Autowired
    private ObservationRepository observationRepository;

    @Autowired
    private EtapeProgressionRepository etapeRepository;

    @Autowired
    private LivrableRepository livrableRepository;

    @Test
    void unStageCommenceEnAttenteSansEncadrant() {
        Stage stage = JeuDeDonnees.stage(em);
        stage.setDateDebut(LocalDate.of(2027, 2, 1));
        stage.setDateFin(LocalDate.of(2027, 6, 30));
        em.flush();
        em.clear();

        Stage relu = stageRepository.findById(stage.getId()).orElseThrow();
        assertThat(relu.getStatut()).isEqualTo(StatutStage.EN_ATTENTE);
        assertThat(relu.getEncadrant()).isNull();
        assertThat(relu.getDateDebut()).isEqualTo(LocalDate.of(2027, 2, 1));
        assertThat(relu.getDateFin()).isEqualTo(LocalDate.of(2027, 6, 30));
        assertThat(relu.getEtudiant()).isNotNull();
        assertThat(relu.getEntreprise()).isNotNull();
        assertThat(relu.getReunions()).isEmpty();
        assertThat(relu.getObservations()).isEmpty();
        assertThat(relu.getEtapes()).isEmpty();
        assertThat(relu.getLivrables()).isEmpty();
    }

    @Test
    void unEtudiantEtUnEnseignantRetrouventLeursStages() {
        Etudiant etudiant = JeuDeDonnees.etudiant(em);
        Enseignant enseignant = JeuDeDonnees.enseignant(em);
        Stage s1 = JeuDeDonnees.stagePourEtudiant(em, etudiant);
        JeuDeDonnees.stagePourEtudiant(em, etudiant);
        s1.setEncadrant(enseignant);
        em.flush();
        em.clear();

        Etudiant etudiantRelu = etudiantRepository.findById(etudiant.getId()).orElseThrow();
        Enseignant enseignantRelu = enseignantRepository.findById(enseignant.getId()).orElseThrow();

        assertThat(etudiantRelu.getStages()).hasSize(2);
        assertThat(enseignantRelu.getStagesEncadres()).hasSize(1);
    }

    @Test
    void retrouveLesStagesDUnEtudiant() {
        Etudiant etudiant = JeuDeDonnees.etudiant(em);
        Stage s1 = JeuDeDonnees.stagePourEtudiant(em, etudiant);
        Stage s2 = JeuDeDonnees.stagePourEtudiant(em, etudiant);
        JeuDeDonnees.stage(em); // le stage d'un autre étudiant
        em.flush();
        em.clear();

        assertThat(stageRepository.findByEtudiantId(etudiant.getId()))
                .extracting(Stage::getId)
                .containsExactlyInAnyOrder(s1.getId(), s2.getId());
    }

    @Test
    void retrouveLesStagesParEncadrantEtCeuxSansEncadrant() {
        Enseignant enseignant = JeuDeDonnees.enseignant(em);
        Stage avec1 = JeuDeDonnees.stage(em);
        Stage avec2 = JeuDeDonnees.stage(em);
        Stage sans = JeuDeDonnees.stage(em);
        avec1.setEncadrant(enseignant);
        avec2.setEncadrant(enseignant);
        em.flush();
        em.clear();

        assertThat(stageRepository.findByEncadrantId(enseignant.getId()))
                .extracting(Stage::getId)
                .containsExactlyInAnyOrder(avec1.getId(), avec2.getId());
        assertThat(stageRepository.findByEncadrantIsNull())
                .extracting(Stage::getId)
                .containsExactly(sans.getId());
    }

    @Test
    void retrouveEtCompteLesStagesParStatut() {
        Stage enCours = JeuDeDonnees.stage(em);
        Stage termine = JeuDeDonnees.stage(em);
        JeuDeDonnees.stage(em); // reste EN_ATTENTE
        enCours.setStatut(StatutStage.EN_COURS);
        termine.setStatut(StatutStage.TERMINE);
        em.flush();
        em.clear();

        assertThat(stageRepository.findByStatut(StatutStage.EN_COURS))
                .extracting(Stage::getId)
                .containsExactly(enCours.getId());
        assertThat(stageRepository.countByStatut(StatutStage.EN_ATTENTE)).isEqualTo(1);
        assertThat(stageRepository.countByStatut(StatutStage.TERMINE)).isEqualTo(1);
        assertThat(stageRepository.countByStatut(StatutStage.VALIDE)).isZero();
    }

    @Test
    void supprimerUnStageSupprimeSesReunionsObservationsEtapesEtLivrables() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant auteur = JeuDeDonnees.enseignant(em);

        Reunion reunion = new Reunion();
        reunion.setDate(LocalDateTime.of(2027, 3, 1, 10, 0));
        reunion.setLieu("Salle 1");
        reunion.setStage(stage);
        stage.getReunions().add(reunion);

        Observation observation = new Observation();
        observation.setContenu("Bon travail");
        observation.setAuteur(auteur);
        observation.setStage(stage);
        stage.getObservations().add(observation);

        EtapeProgression etape = new EtapeProgression();
        etape.setTitre("Analyse");
        etape.setStage(stage);
        stage.getEtapes().add(etape);

        Livrable livrable = new Livrable();
        livrable.setTitre("Rapport");
        livrable.setLien("https://exemple.tn/rapport");
        livrable.setStage(stage);
        stage.getLivrables().add(livrable);

        em.flush();
        em.clear();

        Long stageId = stage.getId();
        assertThat(reunionRepository.findByStageIdOrderByDateDesc(stageId)).hasSize(1);
        assertThat(observationRepository.findByStageId(stageId)).hasSize(1);
        assertThat(etapeRepository.findByStageId(stageId)).hasSize(1);
        assertThat(livrableRepository.findByStageId(stageId)).hasSize(1);

        stageRepository.delete(stageRepository.findById(stageId).orElseThrow());
        em.flush();
        em.clear();

        assertThat(stageRepository.findById(stageId)).isEmpty();
        assertThat(reunionRepository.findByStageIdOrderByDateDesc(stageId)).isEmpty();
        assertThat(observationRepository.findByStageId(stageId)).isEmpty();
        assertThat(etapeRepository.findByStageId(stageId)).isEmpty();
        assertThat(livrableRepository.findByStageId(stageId)).isEmpty();

        // L'auteur de l'observation n'est jamais supprimé par cascade.
        assertThat(enseignantRepository.existsById(auteur.getId())).isTrue();
    }

    @Test
    void retirerUneReunionDuStageLaSupprimeEnBase() {
        Stage stage = JeuDeDonnees.stage(em);
        JeuDeDonnees.reunion(em, stage, LocalDateTime.of(2027, 3, 1, 10, 0));
        JeuDeDonnees.reunion(em, stage, LocalDateTime.of(2027, 3, 8, 10, 0));
        em.flush();
        em.clear();

        Stage relu = stageRepository.findById(stage.getId()).orElseThrow();
        assertThat(relu.getReunions()).hasSize(2);
        relu.getReunions().remove(0);
        em.flush();
        em.clear();

        assertThat(reunionRepository.findByStageIdOrderByDateDesc(stage.getId())).hasSize(1);
    }
}