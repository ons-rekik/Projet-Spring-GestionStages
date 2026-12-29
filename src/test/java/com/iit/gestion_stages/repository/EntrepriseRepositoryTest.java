package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Entreprise;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class EntrepriseRepositoryTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private EntrepriseRepository repository;

    private Entreprise entreprise(String nom) {
        Entreprise e = new Entreprise();
        e.setNom(nom);
        return repository.save(e);
    }

    @Test
    void persisteUneEntrepriseAvecTousSesChamps() {
        Entreprise e = new Entreprise();
        e.setNom("Sopra Steria");
        e.setAdresse("Lac 2, Tunis");
        e.setSecteur("Services numériques");
        e.setEmail("contact@sopra.tn");
        e.setTelephone("71000000");
        e.setTuteur("M. Ben Ali");
        repository.saveAndFlush(e);
        em.clear();

        Entreprise relue = repository.findById(e.getId()).orElseThrow();
        assertThat(relue.getNom()).isEqualTo("Sopra Steria");
        assertThat(relue.getAdresse()).isEqualTo("Lac 2, Tunis");
        assertThat(relue.getSecteur()).isEqualTo("Services numériques");
        assertThat(relue.getEmail()).isEqualTo("contact@sopra.tn");
        assertThat(relue.getTelephone()).isEqualTo("71000000");
        assertThat(relue.getTuteur()).isEqualTo("M. Ben Ali");
    }

    @Test
    void chercheParNomSansTenirCompteDeLaCasseNiDeLaPosition() {
        entreprise("Sopra Steria");
        entreprise("Vermeg");
        entreprise("STEG");
        em.flush();
        em.clear();

        assertThat(repository.findByNomContainingIgnoreCase("ste"))
                .extracting(Entreprise::getNom)
                .containsExactlyInAnyOrder("Sopra Steria", "STEG");
        assertThat(repository.findByNomContainingIgnoreCase("VERMEG")).hasSize(1);
    }

    @Test
    void neRetourneRienQuandAucunNomNeCorrespond() {
        entreprise("Vermeg");
        em.flush();

        assertThat(repository.findByNomContainingIgnoreCase("xyz")).isEmpty();
    }

    @Test
    void refuseUneEntrepriseSansNom() {
        Entreprise sansNom = new Entreprise();
        sansNom.setAdresse("Tunis");

        Throwable erreur = catchThrowable(() -> repository.saveAndFlush(sansNom));

        assertThat(JeuDeDonnees.contientCause(erreur, jakarta.validation.ConstraintViolationException.class))
                .as("une erreur de validation (nom obligatoire) est attendue")
                .isTrue();
    }

    @Test
    void refuseUnEmailInvalide() {
        Entreprise e = new Entreprise();
        e.setNom("Mauvais Email");
        e.setEmail("pas-un-email");

        Throwable erreur = catchThrowable(() -> repository.saveAndFlush(e));

        assertThat(JeuDeDonnees.contientCause(erreur, jakarta.validation.ConstraintViolationException.class))
                .as("une erreur de validation (email invalide) est attendue")
                .isTrue();
    }
}