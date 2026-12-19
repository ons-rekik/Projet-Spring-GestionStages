package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Livrable;
import com.iit.gestion_stages.entity.Stage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class EtapeLivrableChampsTest {

    @PersistenceContext
    private EntityManager em;

    @Test
    void uneEtapeAUneProgressionDe0ParDefautEtPeutEtreModifiee() {
        Stage stage = JeuDeDonnees.stage(em);
        EtapeProgression etape = new EtapeProgression();
        etape.setTitre("Analyse des besoins");
        etape.setStage(stage);
        em.persist(etape);
        em.flush();
        em.clear();

        EtapeProgression relue = em.find(EtapeProgression.class, etape.getId());
        assertThat(relue.getProgression()).isEqualTo(0);

        relue.setProgression(60);
        em.flush();
        em.clear();

        assertThat(em.find(EtapeProgression.class, etape.getId()).getProgression()).isEqualTo(60);
    }

    @Test
    void unLivrablePeutEtreUnFichierEnvoyeDepuisLePc() {
        Stage stage = JeuDeDonnees.stage(em);
        Livrable livrable = new Livrable();
        livrable.setTitre("Rapport de stage");
        livrable.setNomFichier("rapport.pdf");
        livrable.setTypeFichier("application/pdf");
        livrable.setTailleFichier(2_048_576L);
        livrable.setCheminFichier("uploads/1/rapport-1.pdf");
        livrable.setStage(stage);
        em.persist(livrable);
        em.flush();
        em.clear();

        Livrable relu = em.find(Livrable.class, livrable.getId());
        assertThat(relu.getLien()).isNull();
        assertThat(relu.getNomFichier()).isEqualTo("rapport.pdf");
        assertThat(relu.getTypeFichier()).isEqualTo("application/pdf");
        assertThat(relu.getTailleFichier()).isEqualTo(2_048_576L);
        assertThat(relu.getCheminFichier()).isEqualTo("uploads/1/rapport-1.pdf");
    }

    @Test
    void unLivrableAvecUnLienResteValide() {
        Stage stage = JeuDeDonnees.stage(em);
        Livrable livrable = new Livrable();
        livrable.setTitre("Dépôt GitHub");
        livrable.setLien("https://github.com/exemple/projet");
        livrable.setStage(stage);
        em.persist(livrable);
        em.flush();
        em.clear();

        Livrable relu = em.find(Livrable.class, livrable.getId());
        assertThat(relu.getLien()).isEqualTo("https://github.com/exemple/projet");
        assertThat(relu.getNomFichier()).isNull();
        assertThat(relu.getDateDepot()).isNotNull();
    }
}