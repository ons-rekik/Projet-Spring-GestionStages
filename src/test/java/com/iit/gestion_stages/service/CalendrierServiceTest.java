package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.EvenementDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Reunion;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.ReunionRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Calendrier : qui voit quoi, filtre par période, export .ics. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class CalendrierServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private StageRepository stageRepository;
    @Autowired private ReunionRepository reunionRepository;
    @Autowired private SoutenanceRepository soutenanceRepository;

    private CalendrierService service;
    private Etudiant yasmine;
    private Etudiant autre;
    private Enseignant karim;
    private Enseignant sami;

    private final LocalDateTime debut = LocalDateTime.of(2027, 2, 1, 0, 0);
    private final LocalDateTime fin = LocalDateTime.of(2027, 6, 30, 23, 59);

    @BeforeEach
    void preparer() {
        service = new CalendrierService(stageRepository, reunionRepository, soutenanceRepository);
        yasmine = etudiant("Yasmine", "Khelifi", "yasmine.khelifi@iit.tn");
        autre = etudiant("Omar", "Ben Salah", "omar@iit.tn");
        karim = enseignant("Karim", "Mansour", "karim@iit.tn");
        sami = enseignant("Sami", "Trabelsi", "sami@iit.tn");
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("TechCorp");
        em.persist(entreprise);

        Stage stageYasmine = stage(yasmine, karim, entreprise);
        reunion(stageYasmine, LocalDateTime.of(2027, 2, 16, 10, 0), "En ligne");
        reunion(stageYasmine, LocalDateTime.of(2027, 8, 1, 10, 0), "Hors période");
        soutenance(stageYasmine, LocalDateTime.of(2027, 6, 24, 9, 30), "A3", sami);

        Stage stageAutre = stage(autre, sami, entreprise);
        reunion(stageAutre, LocalDateTime.of(2027, 3, 2, 14, 0), "IIT");
        em.flush();
        em.clear();
    }

    @Test
    void etudiantNeVoitQueSesRendezVous() {
        List<EvenementDto> evenements = service.evenements(Role.ETUDIANT, yasmine.getId(), debut, fin);

        assertThat(evenements).extracting(EvenementDto::type).containsExactly("REUNION", "SOUTENANCE");
        assertThat(evenements).extracting(EvenementDto::lieu).containsExactly("En ligne", "A3");
    }

    @Test
    void laReunionHorsPeriodeEstExclue() {
        List<EvenementDto> evenements = service.evenements(Role.ETUDIANT, yasmine.getId(), debut, fin);

        assertThat(evenements).hasSize(2);
        assertThat(evenements).noneMatch(e -> e.dateHeure().getMonthValue() == 8);
    }

    @Test
    void encadrantVoitLesReunionsDeSesEtudiants() {
        List<EvenementDto> evenements = service.evenements(Role.ENSEIGNANT, karim.getId(), debut, fin);

        assertThat(evenements).extracting(EvenementDto::type).containsExactly("REUNION", "SOUTENANCE");
    }

    @Test
    void enseignantVoitLesSoutenancesOuIlEstPresidentSansDoublon() {
        // Sami encadre Omar (une réunion) et préside la soutenance de Yasmine.
        List<EvenementDto> evenements = service.evenements(Role.ENSEIGNANT, sami.getId(), debut, fin);

        assertThat(evenements).extracting(EvenementDto::type).containsExactly("REUNION", "SOUTENANCE");
        assertThat(evenements.get(1).titre()).contains("Yasmine");
    }

    @Test
    void administrateurVoitToutesLesSoutenancesMaisPasLesReunions() {
        List<EvenementDto> evenements = service.evenements(Role.ADMIN, 0L, debut, fin);

        assertThat(evenements).hasSize(1);
        assertThat(evenements.get(0).type()).isEqualTo("SOUTENANCE");
        assertThat(evenements.get(0).lieu()).isEqualTo("A3");
    }

    @Test
    void autreEtudiantNeVoitPasLesRendezVousDeYasmine() {
        List<EvenementDto> evenements = service.evenements(Role.ETUDIANT, autre.getId(), debut, fin);

        assertThat(evenements).hasSize(1);
        assertThat(evenements.get(0).titre()).doesNotContain("Yasmine");
    }

    @Test
    void periodeInvalideEstRefusee() {
        assertThatThrownBy(() -> service.evenements(Role.ADMIN, 0L, fin, debut))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void exportIcsContientLesEvenementsEtEchappeLesVirgules() {
        String ics = service.exporterIcs(service.evenements(Role.ETUDIANT, yasmine.getId(), debut, fin));

        assertThat(ics).startsWith("BEGIN:VCALENDAR");
        assertThat(ics).contains("DTSTART:20270216T100000", "DTSTART:20270624T093000", "LOCATION:A3");
        assertThat(ics).contains("\\,");
        assertThat(ics.split("BEGIN:VEVENT", -1)).hasSize(3);
        assertThat(ics).endsWith("END:VCALENDAR\r\n");
    }

    private Etudiant etudiant(String prenom, String nom, String email) {
        Etudiant e = new Etudiant();
        e.setPrenom(prenom);
        e.setNom(nom);
        e.setEmail(email);
        e.setMotDePasse("secret");
        e.setMatricule("M-" + prenom);
        em.persist(e);
        return e;
    }

    private Enseignant enseignant(String prenom, String nom, String email) {
        Enseignant e = new Enseignant();
        e.setPrenom(prenom);
        e.setNom(nom);
        e.setEmail(email);
        e.setMotDePasse("secret");
        em.persist(e);
        return e;
    }

    private Stage stage(Etudiant etudiant, Enseignant encadrant, Entreprise entreprise) {
        Stage s = new Stage();
        s.setSujet("Sujet de " + etudiant.getPrenom());
        s.setEtudiant(etudiant);
        s.setEncadrant(encadrant);
        s.setEntreprise(entreprise);
        em.persist(s);
        return s;
    }

    private void reunion(Stage stage, LocalDateTime date, String lieu) {
        Reunion r = new Reunion();
        r.setStage(stage);
        r.setDate(date);
        r.setLieu(lieu);
        em.persist(r);
    }

    private void soutenance(Stage stage, LocalDateTime date, String salle, Enseignant president) {
        Soutenance s = new Soutenance();
        s.setStage(stage);
        s.setDateHeure(date);
        s.setSalle(salle);
        s.setPresident(president);
        em.persist(s);
    }
}
