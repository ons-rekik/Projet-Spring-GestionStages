package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.ProfilDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Profil de l'utilisateur connecté et changement de mot de passe. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class ProfilServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private EtudiantRepository etudiantRepository;
    @Autowired private EnseignantRepository enseignantRepository;
    @Autowired private StageRepository stageRepository;

    private final PasswordEncoder encodeur = new BCryptPasswordEncoder();
    private ProfilService service;
    private Etudiant etudiant;
    private Enseignant enseignant;

    @BeforeEach
    void preparer() {
        service = new ProfilService(etudiantRepository, enseignantRepository, stageRepository,
                encodeur, "admin@iit.tn");
        etudiant = new Etudiant();
        etudiant.setNom("Khelifi");
        etudiant.setPrenom("Yasmine");
        etudiant.setEmail("yasmine.khelifi@iit.tn");
        etudiant.setMotDePasse(encodeur.encode("etudiant123"));
        etudiant.setMatricule("M2026-041");
        etudiant.setFiliere("Génie logiciel");
        etudiant.setNiveau("3e année");
        em.persist(etudiant);
        enseignant = new Enseignant();
        enseignant.setNom("Mansour");
        enseignant.setPrenom("Karim");
        enseignant.setEmail("karim@iit.tn");
        enseignant.setMotDePasse(encodeur.encode("enseignant123"));
        enseignant.setSpecialite("Web");
        enseignant.setDepartement("Informatique");
        em.persist(enseignant);
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("TechCorp");
        em.persist(entreprise);
        Stage stage = new Stage();
        stage.setSujet("Plateforme de réservation de rendez-vous médicaux");
        stage.setEtudiant(etudiant);
        stage.setEncadrant(enseignant);
        stage.setEntreprise(entreprise);
        em.persist(stage);
        em.flush();
        em.clear();
    }

    @Test
    void profilEtudiantContientSesInfosEtSonStage() {
        ProfilDto profil = service.profil(etudiant.getId(), Role.ETUDIANT);

        assertThat(profil.email()).isEqualTo("yasmine.khelifi@iit.tn");
        assertThat(profil.matricule()).isEqualTo("M2026-041");
        assertThat(profil.filiere()).isEqualTo("Génie logiciel");
        assertThat(profil.encadrant()).isEqualTo("Karim Mansour");
        assertThat(profil.entreprise()).isEqualTo("TechCorp");
        assertThat(profil.specialite()).isNull();
    }

    @Test
    void profilEnseignantContientSaSpecialite() {
        ProfilDto profil = service.profil(enseignant.getId(), Role.ENSEIGNANT);

        assertThat(profil.specialite()).isEqualTo("Web");
        assertThat(profil.departement()).isEqualTo("Informatique");
        assertThat(profil.matricule()).isNull();
    }

    @Test
    void profilAdminVientDeLaConfiguration() {
        ProfilDto profil = service.profil(0L, Role.ADMIN);

        assertThat(profil.email()).isEqualTo("admin@iit.tn");
        assertThat(profil.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void changerLeMotDePasseLeStockeChiffre() {
        service.changerMotDePasse(etudiant.getId(), Role.ETUDIANT, "etudiant123", "Rendez-vous27");
        em.flush();
        em.clear();

        String stocke = etudiantRepository.findById(etudiant.getId()).orElseThrow().getMotDePasse();
        assertThat(stocke).isNotEqualTo("Rendez-vous27");
        assertThat(encodeur.matches("Rendez-vous27", stocke)).isTrue();
        assertThat(encodeur.matches("etudiant123", stocke)).isFalse();
    }

    @Test
    void ancienMotDePasseIncorrectEstRefuse() {
        assertThatThrownBy(() -> service.changerMotDePasse(etudiant.getId(), Role.ETUDIANT, "faux", "Rendez-vous27"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("actuel est incorrect");
    }

    @Test
    void nouveauIdentiqueALAncienEstRefuse() {
        assertThatThrownBy(() -> service.changerMotDePasse(enseignant.getId(), Role.ENSEIGNANT, "enseignant123", "enseignant123"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("différent");
    }

    @Test
    void lAdministrateurNePeutPasChangerSonMotDePasseIci() {
        assertThatThrownBy(() -> service.changerMotDePasse(0L, Role.ADMIN, "admin123", "Autre-mot-de-passe"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("configuration");
    }
}
