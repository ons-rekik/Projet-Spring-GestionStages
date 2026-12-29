package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.StatistiquesDetailDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EntrepriseRepository;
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

/** Statistiques détaillées du tableau de bord administrateur. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class StatistiquesServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private StageRepository stageRepository;
    @Autowired private EtudiantRepository etudiantRepository;
    @Autowired private EnseignantRepository enseignantRepository;
    @Autowired private EntrepriseRepository entrepriseRepository;
    @Autowired private SoutenanceRepository soutenanceRepository;

    private StatistiquesService service;
    private Entreprise techCorp;
    private Entreprise dataSfax;
    private Enseignant karim;
    private Enseignant sami;
    private int compteur;

    private final LocalDateTime maintenant = LocalDateTime.of(2027, 6, 1, 12, 0);

    @BeforeEach
    void preparer() {
        service = new StatistiquesService(stageRepository, etudiantRepository, enseignantRepository,
                entrepriseRepository, soutenanceRepository);
        techCorp = entreprise("TechCorp");
        dataSfax = entreprise("DataSfax");
        karim = enseignant("Karim", "Mansour");
        sami = enseignant("Sami", "Trabelsi");

        Stage s1 = stage("Génie logiciel", techCorp, karim, StatutStage.EN_COURS, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 1));
        stage("Génie logiciel", techCorp, karim, StatutStage.TERMINE, LocalDate.of(2027, 2, 15), LocalDate.of(2027, 6, 15));
        Stage s3 = stage("Réseaux", dataSfax, sami, StatutStage.SOUTENU, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 5, 1));
        stage(null, dataSfax, null, StatutStage.EN_ATTENTE, null, null);

        soutenance(s1, LocalDateTime.of(2027, 6, 24, 9, 30));
        soutenance(s3, LocalDateTime.of(2027, 5, 20, 10, 0));
        em.flush();
        em.clear();
    }

    @Test
    void repartitionParEntrepriseEtParFiliere() {
        StatistiquesDetailDto d = service.detail(maintenant);

        assertThat(d.parEntreprise()).extracting(StatistiquesDetailDto.Repartition::libelle)
                .containsExactly("DataSfax", "TechCorp");
        assertThat(d.parEntreprise().get(0).valeur()).isEqualTo(2);
        assertThat(d.parFiliere()).extracting(StatistiquesDetailDto.Repartition::libelle)
                .containsExactly("Génie logiciel", "Non renseignée", "Réseaux");
    }

    @Test
    void stagesParMoisDeDebutSontTries() {
        StatistiquesDetailDto d = service.detail(maintenant);

        assertThat(d.parMois()).extracting(StatistiquesDetailDto.Repartition::libelle)
                .containsExactly("2027-02", "2027-03");
        assertThat(d.parMois().get(0).valeur()).isEqualTo(2);
    }

    @Test
    void chargeDesEncadrantsCompteLesStagesActifs() {
        StatistiquesDetailDto d = service.detail(maintenant);

        assertThat(d.chargeEncadrants().get(0).nom()).isEqualTo("Karim Mansour");
        assertThat(d.chargeEncadrants().get(0).actifs()).isEqualTo(2);
        assertThat(d.chargeEncadrants().get(0).total()).isEqualTo(2);
        assertThat(d.chargeEncadrants().get(1).nom()).isEqualTo("Sami Trabelsi");
        assertThat(d.chargeEncadrants().get(1).actifs()).isZero();
        assertThat(d.chargeEncadrants().get(1).total()).isEqualTo(1);
    }

    @Test
    void soutenancesAVenirPasseesEtStagesPretsSansDate() {
        StatistiquesDetailDto d = service.detail(maintenant);

        assertThat(d.soutenancesAVenir()).isEqualTo(1);
        assertThat(d.soutenancesPassees()).isEqualTo(1);
        assertThat(d.stagesPretsSansSoutenance()).isEqualTo(1);
    }

    @Test
    void dureeMoyenneIgnoreLesStagesSansDates() {
        StatistiquesDetailDto d = service.detail(maintenant);

        // 120 j, 120 j et 61 j : moyenne arrondie à 100.
        assertThat(d.dureeMoyenneJours()).isEqualTo(100);
    }

    private Entreprise entreprise(String nom) {
        Entreprise e = new Entreprise();
        e.setNom(nom);
        em.persist(e);
        return e;
    }

    private Enseignant enseignant(String prenom, String nom) {
        Enseignant e = new Enseignant();
        e.setPrenom(prenom);
        e.setNom(nom);
        e.setEmail(prenom.toLowerCase() + "@iit.tn");
        e.setMotDePasse("secret");
        em.persist(e);
        return e;
    }

    private Stage stage(String filiere, Entreprise entreprise, Enseignant encadrant, StatutStage statut,
                        LocalDate debut, LocalDate fin) {
        compteur++;
        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Nom" + compteur);
        etudiant.setPrenom("Prenom" + compteur);
        etudiant.setEmail("e" + compteur + "@iit.tn");
        etudiant.setMotDePasse("secret");
        etudiant.setFiliere(filiere);
        em.persist(etudiant);
        Stage s = new Stage();
        s.setSujet("Sujet " + compteur);
        s.setEtudiant(etudiant);
        s.setEncadrant(encadrant);
        s.setEntreprise(entreprise);
        s.setStatut(statut);
        s.setDateDebut(debut);
        s.setDateFin(fin);
        em.persist(s);
        return s;
    }

    private void soutenance(Stage stage, LocalDateTime date) {
        Soutenance s = new Soutenance();
        s.setStage(stage);
        s.setDateHeure(date);
        s.setSalle("A3");
        em.persist(s);
    }
}
