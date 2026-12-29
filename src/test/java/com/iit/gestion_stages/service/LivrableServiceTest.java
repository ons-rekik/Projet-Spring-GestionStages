package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.LivrableCreateDto;
import com.iit.gestion_stages.dto.LivrableDto;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutEtape;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.LivrableRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Dépôt, téléchargement et suppression des livrables (liens et fichiers), avec un vrai dossier temporaire. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class LivrableServiceTest {

    @TempDir
    Path dossier;

    @PersistenceContext
    private EntityManager em;

    @Autowired private LivrableRepository livrableRepository;
    @Autowired private StageRepository stageRepository;

    private LivrableService service;
    private Stage stage;

    @BeforeEach
    void preparer() {
        service = new LivrableService(livrableRepository, stageRepository,
                new StockageFichierService(dossier.toString()));
        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Gharbi");
        etudiant.setPrenom("Lina");
        etudiant.setEmail("lina@iit.tn");
        etudiant.setMotDePasse("secret");
        etudiant.setMatricule("M1");
        em.persist(etudiant);
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("TechCorp");
        em.persist(entreprise);
        stage = new Stage();
        stage.setSujet("Application Spring Boot");
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        em.persist(stage);
    }

    @Test
    void unLienEstDeposeSansFichier() {
        LivrableDto dto = service.deposer(stage.getId(),
                new LivrableCreateDto("Dépôt GitHub", "https://github.com/lina/projet"));

        assertThat(dto.lien()).isEqualTo("https://github.com/lina/projet");
        assertThat(dto.nomFichier()).isNull();
        assertThat(service.listerParStage(stage.getId())).hasSize(1);
        assertThatThrownBy(() -> service.telecharger(dto.id()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("lien");
    }

    @Test
    void unFichierEstStockeSurLeDisqueEtDecritEnBase() throws IOException {
        LivrableDto dto = service.deposerFichier(stage.getId(), "  Rapport v1  ", fichier("rapport_v1.pdf", "contenu"));

        assertThat(dto.titre()).isEqualTo("Rapport v1");
        assertThat(dto.nomFichier()).isEqualTo("rapport_v1.pdf");
        assertThat(dto.tailleFichier()).isEqualTo(7L);
        assertThat(dto.lien()).isNull();
        assertThat(fichiersStockes()).isEqualTo(1L);

        LivrableService.FichierLivrable telecharge = service.telecharger(dto.id());
        assertThat(telecharge.nom()).isEqualTo("rapport_v1.pdf");
        assertThat(Files.readString(telecharge.ressource().getFile().toPath(), StandardCharsets.UTF_8))
                .isEqualTo("contenu");
    }

    @Test
    void supprimerUnLivrableSupprimeAussiSonFichier() {
        LivrableDto dto = service.deposerFichier(stage.getId(), "Rapport", fichier("rapport.pdf", "contenu"));
        assertThat(fichiersStockes()).isEqualTo(1L);

        service.supprimer(dto.id());

        assertThat(fichiersStockes()).isZero();
        assertThat(service.listerParStage(stage.getId())).isEmpty();
    }

    @Test
    void unTitreVideOuTropLongEstRefuseSansRienStocker() {
        assertThatThrownBy(() -> service.deposerFichier(stage.getId(), "  ", fichier("a.pdf", "x")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("titre est obligatoire");
        assertThatThrownBy(() -> service.deposerFichier(stage.getId(), "t".repeat(151), fichier("a.pdf", "x")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("150");

        assertThat(fichiersStockes()).isZero();
        assertThat(service.listerParStage(stage.getId())).isEmpty();
    }

    @Test
    void unFichierInterditNeCreeNiLivrableNiFichier() {
        assertThatThrownBy(() -> service.deposerFichier(stage.getId(), "Virus", fichier("virus.exe", "MZ")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Type de fichier non autorisé");

        assertThat(fichiersStockes()).isZero();
        assertThat(service.listerParStage(stage.getId())).isEmpty();
    }

    @Test
    void unStageOuUnLivrableInexistantDonneUneErreur404() {
        assertThatThrownBy(() -> service.deposerFichier(999_999L, "Rapport", fichier("a.pdf", "x")))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.listerParStage(999_999L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.telecharger(999_999L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.supprimer(999_999L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void unLivrableDUneEtapeTermineeOuValideeNePeutPasEtreSupprime() {
        EtapeProgression terminee = etape("Analyse", StatutEtape.TERMINEE, false);
        EtapeProgression validee = etape("Conception", StatutEtape.VALIDEE, true);
        LivrableDto d1 = deposerPour(terminee);
        LivrableDto d2 = deposerPour(validee);

        assertThatThrownBy(() -> service.supprimer(d1.id()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("terminée ou validée");
        assertThatThrownBy(() -> service.supprimer(d2.id()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("terminée ou validée");
        assertThat(service.listerParStage(stage.getId())).hasSize(2);
    }

    @Test
    void unLivrableSansEtapeOuDUneEtapeEnCoursPeutEtreSupprime() {
        EtapeProgression enCours = etape("Développement", StatutEtape.EN_COURS, false);
        LivrableDto avecEtape = deposerPour(enCours);
        LivrableDto sansEtape = service.deposer(stage.getId(), new LivrableCreateDto("Ancien", "https://exemple.tn/a"));

        service.supprimer(avecEtape.id());
        service.supprimer(sansEtape.id());

        assertThat(service.listerParStage(stage.getId())).isEmpty();
    }

    // ---------- Outils de test ----------

    private EtapeProgression etape(String titre, StatutEtape statut, boolean validee) {
        EtapeProgression e = new EtapeProgression();
        e.setStage(stage);
        e.setTitre(titre);
        e.setStatut(statut);
        e.setValidee(validee);
        em.persist(e);
        return e;
    }

    private LivrableDto deposerPour(EtapeProgression etape) {
        LivrableDto cree = service.deposer(stage.getId(), new LivrableCreateDto("Livrable " + etape.getTitre(), "https://exemple.tn/x"));
        livrableRepository.findById(cree.id()).orElseThrow().setEtape(etape);
        em.flush();
        em.clear();
        return cree;
    }


    private long fichiersStockes() {
        try (Stream<Path> parcours = Files.walk(dossier)) {
            return parcours.filter(Files::isRegularFile).count();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private MultipartFile fichier(String nom, String contenu) {
        byte[] octets = contenu.getBytes(StandardCharsets.UTF_8);
        return new FauxFichier(nom, octets, octets.length);
    }

    private record FauxFichier(String nom, byte[] contenu, long taille) implements MultipartFile {
        @Override public String getName() { return "fichier"; }
        @Override public String getOriginalFilename() { return nom; }
        @Override public String getContentType() { return "application/octet-stream"; }
        @Override public boolean isEmpty() { return taille == 0; }
        @Override public long getSize() { return taille; }
        @Override public byte[] getBytes() { return contenu; }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(contenu); }
        @Override public void transferTo(File destination) throws IOException { Files.write(destination.toPath(), contenu); }
    }
}
