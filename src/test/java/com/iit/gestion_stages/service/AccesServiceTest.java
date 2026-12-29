package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Livrable;
import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.Observation;
import com.iit.gestion_stages.entity.Reunion;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EtapeProgressionRepository;
import com.iit.gestion_stages.repository.LivrableRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import com.iit.gestion_stages.repository.ObservationRepository;
import com.iit.gestion_stages.repository.ReunionRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Règles de propriété : chacun ne touche qu'à ses propres données (base H2, vrai service). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class AccesServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private StageRepository stageRepository;
    @Autowired private EtapeProgressionRepository etapeRepository;
    @Autowired private LivrableRepository livrableRepository;
    @Autowired private ReunionRepository reunionRepository;
    @Autowired private ObservationRepository observationRepository;
    @Autowired private DemandeEncadrementRepository demandeRepository;
    @Autowired private SoutenanceRepository soutenanceRepository;
    @Autowired private NotificationRepository notificationRepository;

    private AccesService acces;
    private int compteur;

    private Etudiant lina;
    private Etudiant yasmine;
    private Enseignant sami;
    private Enseignant karim;
    private Stage stageDeLina;
    private Stage stageDeYasmine;

    @BeforeEach
    void preparer() {
        acces = new AccesService(stageRepository, etapeRepository, livrableRepository, reunionRepository,
                observationRepository, demandeRepository, soutenanceRepository, notificationRepository);
        lina = etudiant();
        yasmine = etudiant();
        sami = enseignant();
        karim = enseignant();
        stageDeLina = stage(lina, sami);
        stageDeYasmine = stage(yasmine, karim);
    }

    // ---------- Stage ----------

    @Test
    void unEtudiantVoitSonStageMaisPasCeluiDUnAutre() {
        Authentication moi = jeton(lina.getId(), Role.ETUDIANT);

        assertThatCode(() -> acces.verifierStage(stageDeLina.getId(), moi)).doesNotThrowAnyException();
        assertThatThrownBy(() -> acces.verifierStage(stageDeYasmine.getId(), moi))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unEnseignantVoitSesStagiairesMaisPasLesAutres() {
        Authentication moi = jeton(sami.getId(), Role.ENSEIGNANT);

        assertThatCode(() -> acces.verifierStage(stageDeLina.getId(), moi)).doesNotThrowAnyException();
        assertThatThrownBy(() -> acces.verifierStage(stageDeYasmine.getId(), moi))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unStageSansEncadrantNEstVisibleQueDeSonEtudiantEtDeLAdmin() {
        Stage libre = stage(lina, null);

        assertThatThrownBy(() -> acces.verifierStage(libre.getId(), jeton(sami.getId(), Role.ENSEIGNANT)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatCode(() -> acces.verifierStage(libre.getId(), jeton(lina.getId(), Role.ETUDIANT)))
                .doesNotThrowAnyException();
        assertThatCode(() -> acces.verifierStage(libre.getId(), jeton(0L, Role.ADMIN))).doesNotThrowAnyException();
    }

    @Test
    void lAdministrationVoitTout() {
        Authentication admin = jeton(0L, Role.ADMIN);

        assertThatCode(() -> acces.verifierStage(stageDeLina.getId(), admin)).doesNotThrowAnyException();
        assertThatCode(() -> acces.verifierStage(stageDeYasmine.getId(), admin)).doesNotThrowAnyException();
        assertThatCode(() -> acces.verifierAdmin(admin)).doesNotThrowAnyException();
    }

    @Test
    void seulLAdministrationPasseLeControleAdmin() {
        assertThatThrownBy(() -> acces.verifierAdmin(jeton(sami.getId(), Role.ENSEIGNANT)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierAdmin(jeton(lina.getId(), Role.ETUDIANT)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unStageInexistantDonneUne404PourUnNonAdmin() {
        assertThatThrownBy(() -> acces.verifierStage(999_999L, jeton(lina.getId(), Role.ETUDIANT)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- Jeton ----------

    @Test
    void sansJetonOuAvecUnJetonIncompletOnRefuse() {
        assertThatThrownBy(() -> acces.verifierStage(stageDeLina.getId(), null))
                .isInstanceOf(AccessDeniedException.class);

        Jwt sansRole = Jwt.withTokenValue("t").header("alg", "HS256").subject(String.valueOf(lina.getId())).build();
        assertThatThrownBy(() -> acces.verifierStage(stageDeLina.getId(), new JwtAuthenticationToken(sansRole)))
                .isInstanceOf(AccessDeniedException.class);

        Jwt sujetIllisible = Jwt.withTokenValue("t").header("alg", "HS256").subject("abc").claim("role", "ETUDIANT").build();
        assertThatThrownBy(() -> acces.verifierStage(stageDeLina.getId(), new JwtAuthenticationToken(sujetIllisible)))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- Éléments d'un stage ----------

    @Test
    void lesElementsDUnStageSuiventLesDroitsDuStage() {
        EtapeProgression etape = etape(stageDeLina);
        Livrable livrable = livrable(stageDeLina);
        Reunion reunion = reunion(stageDeLina);
        Observation observation = observation(stageDeLina, sami);
        Authentication linaJeton = jeton(lina.getId(), Role.ETUDIANT);
        Authentication yasmineJeton = jeton(yasmine.getId(), Role.ETUDIANT);
        Authentication samiJeton = jeton(sami.getId(), Role.ENSEIGNANT);
        Authentication karimJeton = jeton(karim.getId(), Role.ENSEIGNANT);

        assertThatCode(() -> {
            acces.verifierEtape(etape.getId(), linaJeton);
            acces.verifierLivrable(livrable.getId(), linaJeton);
            acces.verifierReunion(reunion.getId(), samiJeton);
            acces.verifierObservation(observation.getId(), samiJeton);
        }).doesNotThrowAnyException();

        assertThatThrownBy(() -> acces.verifierEtape(etape.getId(), yasmineJeton)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierLivrable(livrable.getId(), yasmineJeton)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierReunion(reunion.getId(), karimJeton)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierObservation(observation.getId(), karimJeton)).isInstanceOf(AccessDeniedException.class);
    }

    // ---------- Demandes d'encadrement ----------

    @Test
    void seulLEnseignantVisePeutRepondreAUneDemande() {
        Stage sansEncadrant = stage(yasmine, null);
        DemandeEncadrement demande = demande(sansEncadrant, sami);

        assertThatCode(() -> acces.verifierDemande(demande.getId(), jeton(sami.getId(), Role.ENSEIGNANT)))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> acces.verifierDemande(demande.getId(), jeton(karim.getId(), Role.ENSEIGNANT)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void lIdentifiantEnseignantEnvoyeDoitEtreCeluiDuJeton() {
        Authentication samiJeton = jeton(sami.getId(), Role.ENSEIGNANT);

        assertThatCode(() -> acces.verifierEnseignant(sami.getId(), samiJeton)).doesNotThrowAnyException();
        assertThatThrownBy(() -> acces.verifierEnseignant(karim.getId(), samiJeton))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierEnseignant(sami.getId(), jeton(lina.getId(), Role.ETUDIANT)))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- Soutenance ----------

    @Test
    void lesMembresDuJuryVoientLaSoutenanceMaisPasUnAutreEnseignant() {
        Enseignant president = enseignant();
        Enseignant autre = enseignant();
        soutenance(stageDeLina, president, karim);

        assertThatCode(() -> acces.verifierSoutenance(stageDeLina.getId(), jeton(president.getId(), Role.ENSEIGNANT)))
                .doesNotThrowAnyException();
        assertThatCode(() -> acces.verifierSoutenance(stageDeLina.getId(), jeton(karim.getId(), Role.ENSEIGNANT)))
                .doesNotThrowAnyException();
        assertThatCode(() -> acces.verifierSoutenance(stageDeLina.getId(), jeton(lina.getId(), Role.ETUDIANT)))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> acces.verifierSoutenance(stageDeLina.getId(), jeton(autre.getId(), Role.ENSEIGNANT)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierSoutenance(stageDeLina.getId(), jeton(yasmine.getId(), Role.ETUDIANT)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void lePresidentNeVoitPasLeSuiviDuStage() {
        Enseignant president = enseignant();
        soutenance(stageDeLina, president, karim);

        assertThatThrownBy(() -> acces.verifierStage(stageDeLina.getId(), jeton(president.getId(), Role.ENSEIGNANT)))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- Notifications ----------

    @Test
    void chacunNeLitQueSesNotifications() {
        Notification pourLina = notification(lina.getId(), null);
        Notification pourAdmin = notification(null, Role.ADMIN);
        Authentication linaJeton = jeton(lina.getId(), Role.ETUDIANT);
        Authentication admin = jeton(0L, Role.ADMIN);

        assertThatCode(() -> acces.verifierNotification(pourLina.getId(), linaJeton)).doesNotThrowAnyException();
        assertThatCode(() -> acces.verifierNotification(pourAdmin.getId(), admin)).doesNotThrowAnyException();
        assertThatThrownBy(() -> acces.verifierNotification(pourLina.getId(), jeton(yasmine.getId(), Role.ETUDIANT)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierNotification(pourAdmin.getId(), linaJeton))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.verifierNotification(pourLina.getId(), admin))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void lesParametresDeNotificationNeServentQueALAdministration() {
        var etudiante = acces.cibleNotifications(jeton(lina.getId(), Role.ETUDIANT), yasmine.getId(), Role.ADMIN);
        assertThat(etudiante.destinataireId()).isEqualTo(lina.getId());
        assertThat(etudiante.role()).isNull();

        var admin = acces.cibleNotifications(jeton(0L, Role.ADMIN), null, Role.ADMIN);
        assertThat(admin.destinataireId()).isNull();
        assertThat(admin.role()).isEqualTo(Role.ADMIN);
    }

    // ---------- Données de test ----------

    private Authentication jeton(Long id, Role role) {
        Jwt jwt = Jwt.withTokenValue("jeton").header("alg", "HS256")
                .subject(String.valueOf(id)).claim("role", role.name()).build();
        return new JwtAuthenticationToken(jwt);
    }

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

    private Stage stage(Etudiant etudiant, Enseignant encadrant) {
        int n = ++compteur;
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Entreprise " + n);
        em.persist(entreprise);

        Stage stage = new Stage();
        stage.setSujet("Sujet " + n);
        stage.setEtudiant(etudiant);
        stage.setEncadrant(encadrant);
        stage.setEntreprise(entreprise);
        em.persist(stage);
        return stage;
    }

    private EtapeProgression etape(Stage stage) {
        EtapeProgression e = new EtapeProgression();
        e.setTitre("Conception");
        e.setStage(stage);
        em.persist(e);
        return e;
    }

    private Livrable livrable(Stage stage) {
        Livrable l = new Livrable();
        l.setTitre("Rapport");
        l.setLien("https://exemple.tn/rapport");
        l.setStage(stage);
        em.persist(l);
        return l;
    }

    private Reunion reunion(Stage stage) {
        Reunion r = new Reunion();
        r.setDate(LocalDateTime.of(2027, 3, 1, 10, 0));
        r.setStage(stage);
        em.persist(r);
        return r;
    }

    private Observation observation(Stage stage, Enseignant auteur) {
        Observation o = new Observation();
        o.setContenu("Bon travail");
        o.setAuteur(auteur);
        o.setStage(stage);
        em.persist(o);
        return o;
    }

    private DemandeEncadrement demande(Stage stage, Enseignant enseignant) {
        DemandeEncadrement d = new DemandeEncadrement();
        d.setStage(stage);
        d.setEnseignant(enseignant);
        d.setTour(1);
        d.setOrdre(1);
        d.setStatut(StatutDemande.EN_ATTENTE);
        d.setDateEnvoi(LocalDateTime.of(2027, 1, 10, 9, 0));
        em.persist(d);
        return d;
    }

    private Soutenance soutenance(Stage stage, Enseignant president, Enseignant rapporteur) {
        Soutenance s = new Soutenance();
        s.setStage(stage);
        s.setDateHeure(LocalDateTime.of(2027, 7, 5, 10, 0));
        s.setSalle("B2");
        s.setPresident(president);
        s.setRapporteur(rapporteur);
        em.persist(s);
        return s;
    }

    private Notification notification(Long destinataireId, Role role) {
        Notification n = new Notification();
        n.setType(TypeNotification.DEMANDE_ENCADREMENT);
        n.setMessage("Message");
        n.setDestinataireId(destinataireId);
        n.setDestinataireRole(role);
        n.setStageId(1L);
        em.persist(n);
        return n;
    }
}
