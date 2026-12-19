package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class SoutenanceRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private SoutenanceRepository repository;

    private Soutenance soutenance(Stage stage, LocalDateTime dateHeure, String salle,
                                  Enseignant president, Enseignant rapporteur) {
        Soutenance s = new Soutenance();
        s.setStage(stage);
        s.setDateHeure(dateHeure);
        s.setSalle(salle);
        s.setPresident(president);
        s.setRapporteur(rapporteur);
        return s;
    }

    @Test
    void persisteUneSoutenanceAvecSonJuryEtLaDureeParDefaut() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant president = JeuDeDonnees.enseignant(em);
        Enseignant rapporteur = JeuDeDonnees.enseignant(em);
        LocalDateTime date = LocalDateTime.of(2027, 7, 5, 9, 0);

        Soutenance s = repository.saveAndFlush(soutenance(stage, date, "B12", president, rapporteur));
        em.clear();

        Soutenance relue = repository.findById(s.getId()).orElseThrow();
        assertThat(relue.getDureeMinutes()).isEqualTo(45);
        assertThat(relue.getSalle()).isEqualTo("B12");
        assertThat(relue.getDateHeure()).isEqualTo(date);
        assertThat(relue.getStage().getId()).isEqualTo(stage.getId());
        assertThat(relue.getPresident().getId()).isEqualTo(president.getId());
        assertThat(relue.getRapporteur().getId()).isEqualTo(rapporteur.getId());
    }

    @Test
    void retrouveLaSoutenanceParStage() {
        Stage avec = JeuDeDonnees.stage(em);
        Stage sans = JeuDeDonnees.stage(em);
        repository.saveAndFlush(soutenance(avec, LocalDateTime.of(2027, 7, 5, 9, 0), "A1", null, null));
        em.clear();

        assertThat(repository.findByStageId(avec.getId())).isPresent();
        assertThat(repository.findByStageId(sans.getId())).isEmpty();
    }

    @Test
    void refuseDeuxSoutenancesPourLeMemeStage() {
        Stage stage = JeuDeDonnees.stage(em);
        repository.saveAndFlush(soutenance(stage, LocalDateTime.of(2027, 7, 5, 9, 0), "A1", null, null));

        Soutenance deuxieme = soutenance(stage, LocalDateTime.of(2027, 7, 6, 9, 0), "A2", null, null);

        assertThatThrownBy(() -> repository.saveAndFlush(deuxieme))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void retrouveLesSoutenancesDansUneFenetreDeTemps() {
        Stage s1 = JeuDeDonnees.stage(em);
        Stage s2 = JeuDeDonnees.stage(em);
        Stage s3 = JeuDeDonnees.stage(em);
        repository.save(soutenance(s1, LocalDateTime.of(2027, 7, 5, 9, 0), "A1", null, null));
        repository.save(soutenance(s2, LocalDateTime.of(2027, 7, 5, 11, 0), "A2", null, null));
        repository.save(soutenance(s3, LocalDateTime.of(2027, 7, 8, 9, 0), "A1", null, null));
        em.flush();
        em.clear();

        List<Soutenance> duJour = repository.findByDateHeureBetween(
                LocalDateTime.of(2027, 7, 5, 0, 0), LocalDateTime.of(2027, 7, 5, 23, 59));

        assertThat(duJour).hasSize(2);
        assertThat(duJour).extracting(Soutenance::getSalle).containsExactlyInAnyOrder("A1", "A2");
    }

    @Test
    void saitSiUnEnseignantFaitPartieDUnJury() {
        Stage stage = JeuDeDonnees.stage(em);
        Enseignant president = JeuDeDonnees.enseignant(em);
        Enseignant rapporteur = JeuDeDonnees.enseignant(em);
        Enseignant libre = JeuDeDonnees.enseignant(em);
        repository.saveAndFlush(soutenance(stage, LocalDateTime.of(2027, 7, 5, 9, 0), "A1", president, rapporteur));

        assertThat(repository.existsByPresidentIdOrRapporteurId(president.getId(), president.getId())).isTrue();
        assertThat(repository.existsByPresidentIdOrRapporteurId(rapporteur.getId(), rapporteur.getId())).isTrue();
        assertThat(repository.existsByPresidentIdOrRapporteurId(libre.getId(), libre.getId())).isFalse();
    }
}