package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.enums.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class UtilisateurRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Test
    void unEtudiantEstEnregistreAvecLeRoleEtSesInformations() {
        Etudiant etudiant = JeuDeDonnees.etudiant(em);
        em.flush();
        em.clear();

        Etudiant relu = etudiantRepository.findById(etudiant.getId()).orElseThrow();
        assertThat(relu.getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(relu.getNom()).isEqualTo(etudiant.getNom());
        assertThat(relu.getMatricule()).isEqualTo(etudiant.getMatricule());
        assertThat(relu.getFiliere()).isEqualTo("GL");
        assertThat(relu.getNiveau()).isEqualTo("3");
    }

    @Test
    void unEnseignantEstEnregistreAvecLeRoleEtSesInformations() {
        Enseignant enseignant = JeuDeDonnees.enseignant(em);
        em.flush();
        em.clear();

        Enseignant relu = enseignantRepository.findById(enseignant.getId()).orElseThrow();
        assertThat(relu.getRole()).isEqualTo(Role.ENSEIGNANT);
        assertThat(relu.getSpecialite()).isEqualTo("Java");
        assertThat(relu.getDepartement()).isEqualTo("Informatique");
    }

    @Test
    void retrouveUnEtudiantParEmail() {
        Etudiant etudiant = JeuDeDonnees.etudiant(em);
        em.flush();
        em.clear();

        assertThat(etudiantRepository.findByEmail(etudiant.getEmail()))
                .isPresent()
                .get().extracting(Etudiant::getId).isEqualTo(etudiant.getId());
        assertThat(etudiantRepository.findByEmail("inconnu@iit.tn")).isEmpty();
    }

    @Test
    void retrouveUnEnseignantParEmailSansConfondreAvecLesEtudiants() {
        Enseignant enseignant = JeuDeDonnees.enseignant(em);
        Etudiant etudiant = JeuDeDonnees.etudiant(em);
        em.flush();
        em.clear();

        assertThat(enseignantRepository.findByEmail(enseignant.getEmail())).isPresent();
        assertThat(enseignantRepository.findByEmail(etudiant.getEmail())).isEmpty();
        assertThat(etudiantRepository.findByEmail(enseignant.getEmail())).isEmpty();
    }

    @Test
    void retrouveLesEtudiantsParFiliere() {
        Etudiant gl1 = JeuDeDonnees.etudiant(em);
        Etudiant gl2 = JeuDeDonnees.etudiant(em);
        Etudiant rt = JeuDeDonnees.etudiant(em);
        rt.setFiliere("RT");
        em.flush();
        em.clear();

        assertThat(etudiantRepository.findByFiliere("GL"))
                .extracting(Etudiant::getId)
                .containsExactlyInAnyOrder(gl1.getId(), gl2.getId());
        assertThat(etudiantRepository.findByFiliere("RT")).hasSize(1);
        assertThat(etudiantRepository.findByFiliere("INEXISTANTE")).isEmpty();
    }

    @Test
    void refuseUnEmailDejaUtiliseParUnAutreUtilisateur() {
        Etudiant etudiant = JeuDeDonnees.etudiant(em);
        em.flush();

        Enseignant doublon = new Enseignant();
        doublon.setNom("Doublon");
        doublon.setPrenom("Email");
        doublon.setEmail(etudiant.getEmail());

        assertThatThrownBy(() -> enseignantRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refuseUnUtilisateurSansNom() {
        Enseignant sansNom = new Enseignant();
        sansNom.setPrenom("Sans");
        sansNom.setEmail("sans.nom@iit.tn");

        Throwable erreur = catchThrowable(() -> enseignantRepository.saveAndFlush(sansNom));

        assertThat(JeuDeDonnees.contientCause(erreur, jakarta.validation.ConstraintViolationException.class))
                .as("une erreur de validation (nom obligatoire) est attendue")
                .isTrue();
    }

    @Test
    void refuseUnEmailInvalide() {
        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Test");
        etudiant.setPrenom("Email");
        etudiant.setEmail("pas-un-email");

        Throwable erreur = catchThrowable(() -> etudiantRepository.saveAndFlush(etudiant));

        assertThat(JeuDeDonnees.contientCause(erreur, jakarta.validation.ConstraintViolationException.class))
                .as("une erreur de validation (email invalide) est attendue")
                .isTrue();
    }
}