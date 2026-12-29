package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Exports CSV : en-têtes, contenu et protection contre les formules Excel. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class ExportServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private EtudiantRepository etudiantRepository;
    @Autowired private StageRepository stageRepository;
    @Autowired private SoutenanceRepository soutenanceRepository;

    private ExportService service;

    @BeforeEach
    void preparer() {
        service = new ExportService(etudiantRepository, stageRepository, soutenanceRepository);
        Etudiant yasmine = new Etudiant();
        yasmine.setNom("Khelifi");
        yasmine.setPrenom("Yasmine");
        yasmine.setEmail("yasmine.khelifi@iit.tn");
        yasmine.setMotDePasse("secret");
        yasmine.setMatricule("M2026-041");
        yasmine.setFiliere("Génie logiciel");
        yasmine.setNiveau("3e année");
        em.persist(yasmine);
        Enseignant karim = new Enseignant();
        karim.setNom("Mansour");
        karim.setPrenom("Karim");
        karim.setEmail("karim@iit.tn");
        karim.setMotDePasse("secret");
        em.persist(karim);
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("TechCorp");
        em.persist(entreprise);
        Stage stage = new Stage();
        stage.setSujet("=Plateforme de réservation, version 1");
        stage.setEtudiant(yasmine);
        stage.setEncadrant(karim);
        stage.setEntreprise(entreprise);
        stage.setStatut(StatutStage.EN_COURS);
        stage.setDateDebut(LocalDate.of(2027, 2, 1));
        stage.setDateFin(LocalDate.of(2027, 6, 30));
        em.persist(stage);
        Soutenance soutenance = new Soutenance();
        soutenance.setStage(stage);
        soutenance.setDateHeure(LocalDateTime.of(2027, 6, 24, 9, 30));
        soutenance.setSalle("A3");
        soutenance.setPresident(karim);
        em.persist(soutenance);
        em.flush();
        em.clear();
    }

    @Test
    void etudiantsCommenceParLeBomEtContientLEntete() {
        String csv = service.etudiants();

        assertThat(csv).startsWith("\uFEFFNom;Prénom;E-mail;Matricule;Filière;Niveau\r\n");
        assertThat(csv).contains("Khelifi;Yasmine;yasmine.khelifi@iit.tn;M2026-041;Génie logiciel;3e année");
    }

    @Test
    void stagesContientStatutEnFrancaisDatesEtSoutenance() {
        String csv = service.stages();

        assertThat(csv).contains("Yasmine Khelifi", "TechCorp", "Karim Mansour", "01/02/2027", "30/06/2027",
                "En cours", "24/06/2027 09:30", "A3");
    }

    @Test
    void unSujetCommencantParEgalEstNeutraliseEtLaVirguleNeCasseRien() {
        String csv = service.stages();

        assertThat(csv).contains("'=Plateforme de réservation, version 1");
        assertThat(csv).doesNotContain(";=Plateforme");
    }

    @Test
    void soutenancesListeLeJury() {
        String csv = service.soutenances();

        assertThat(csv).startsWith("\uFEFFDate;Heure;Durée (min);Salle;");
        assertThat(csv).contains("24/06/2027;09:30;45;A3;Yasmine Khelifi");
        assertThat(csv).contains("Karim Mansour;Karim Mansour;");
    }
}
