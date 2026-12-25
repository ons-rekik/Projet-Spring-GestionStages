package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.ImportResultatDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.Charset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Import CSV d'étudiants : lignes valides créées, lignes en erreur signalées, rien n'est jamais écrasé. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class ImportEtudiantsServiceTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private EtudiantRepository etudiantRepository;
    @Autowired private EnseignantRepository enseignantRepository;

    private final PasswordEncoder encodeur = new BCryptPasswordEncoder();
    private ImportEtudiantsService service;

    @BeforeEach
    void preparer() {
        service = new ImportEtudiantsService(etudiantRepository, enseignantRepository, encodeur);
        Enseignant karim = new Enseignant();
        karim.setNom("Mansour");
        karim.setPrenom("Karim");
        karim.setEmail("karim@iit.tn");
        karim.setMotDePasse("secret");
        em.persist(karim);
        Etudiant existant = new Etudiant();
        existant.setNom("Gharbi");
        existant.setPrenom("Lina");
        existant.setEmail("lina@iit.tn");
        existant.setMotDePasse("secret");
        em.persist(existant);
        em.flush();
    }

    @Test
    void importeLesLignesValides() {
        String csv = "nom;prenom;email;matricule;filiere;niveau\n"
                + "Khelifi;Yasmine;yasmine.khelifi@iit.tn;M2026-041;Génie logiciel;3e année\n"
                + "Ben Salah;Omar;omar@iit.tn;M2026-042;Génie logiciel;3e année\n";

        ImportResultatDto resultat = service.importer(csv);

        assertThat(resultat.lignesLues()).isEqualTo(2);
        assertThat(resultat.crees()).isEqualTo(2);
        assertThat(resultat.erreurs()).isEmpty();
        Etudiant cree = etudiantRepository.findByEmail("yasmine.khelifi@iit.tn").orElseThrow();
        assertThat(cree.getMatricule()).isEqualTo("M2026-041");
        assertThat(cree.getFiliere()).isEqualTo("Génie logiciel");
    }

    @Test
    void leMotDePasseTemporaireFonctionneEtEstStockeChiffre() {
        ImportResultatDto resultat = service.importer("nom;prenom;email\nKhelifi;Yasmine;yasmine.khelifi@iit.tn\n");

        String temporaire = resultat.comptes().get(0).motDePasseTemporaire();
        String stocke = etudiantRepository.findByEmail("yasmine.khelifi@iit.tn").orElseThrow().getMotDePasse();
        assertThat(temporaire).hasSize(10);
        assertThat(stocke).isNotEqualTo(temporaire);
        assertThat(encodeur.matches(temporaire, stocke)).isTrue();
    }

    @Test
    void lesLignesEnErreurSontSignaleesAvecLeurNumero() {
        String csv = "nom;prenom;email\n"
                + "Khelifi;Yasmine;yasmine.khelifi@iit.tn\n"
                + ";Omar;omar@iit.tn\n"
                + "Trabelsi;Ali;pas-un-email\n"
                + "Gharbi;Rim;lina@iit.tn\n"
                + "Mansour;Karim;karim@iit.tn\n"
                + "Doublon;Yasmine;YASMINE.KHELIFI@iit.tn\n";

        ImportResultatDto resultat = service.importer(csv);

        assertThat(resultat.crees()).isEqualTo(1);
        assertThat(resultat.erreurs()).extracting(ImportResultatDto.Erreur::ligne).containsExactly(3, 4, 5, 6, 7);
        assertThat(resultat.erreurs().get(0).message()).contains("obligatoires");
        assertThat(resultat.erreurs().get(1).message()).contains("invalide");
        assertThat(resultat.erreurs().get(2).message()).contains("déjà utilisé");
        assertThat(resultat.erreurs().get(3).message()).contains("déjà utilisé");
        assertThat(resultat.erreurs().get(4).message()).contains("double");
    }

    @Test
    void unEtudiantExistantNEstJamaisEcrase() {
        service.importer("nom;prenom;email\nAutre;Nom;lina@iit.tn\n");

        assertThat(etudiantRepository.findByEmail("lina@iit.tn").orElseThrow().getNom()).isEqualTo("Gharbi");
    }

    @Test
    void entetesAvecAccentsEtVirgulesSontReconnus() {
        ImportResultatDto resultat = service.importer("Nom,Prénom,E-mail,Matricule\nKhelifi,Yasmine,yasmine.khelifi@iit.tn,M1\n");

        assertThat(resultat.crees()).isEqualTo(1);
        assertThat(etudiantRepository.findByEmail("yasmine.khelifi@iit.tn").orElseThrow().getPrenom()).isEqualTo("Yasmine");
    }

    @Test
    void leBomEtLesLignesVidesSontIgnores() {
        ImportResultatDto resultat = service.importer("\uFEFFnom;prenom;email\r\n\r\nKhelifi;Yasmine;yasmine.khelifi@iit.tn\r\n\r\n");

        assertThat(resultat.crees()).isEqualTo(1);
    }

    @Test
    void colonneObligatoireManquanteEstRefusee() {
        assertThatThrownBy(() -> service.importer("nom;prenom\nKhelifi;Yasmine\n"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("email");
    }

    @Test
    void fichierVideOuSansDonneesEstRefuse() {
        assertThatThrownBy(() -> service.importer("  \n")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.importer("nom;prenom;email\n")).isInstanceOf(BusinessException.class);
    }

    @Test
    void tropDeLignesEstRefuse() {
        StringBuilder csv = new StringBuilder("nom;prenom;email\n");
        for (int i = 0; i <= ImportEtudiantsService.MAX_LIGNES; i++) {
            csv.append("N").append(i).append(";P;e").append(i).append("@iit.tn\n");
        }

        assertThatThrownBy(() -> service.importer(csv.toString()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("maximum");
    }

    @Test
    void lireTexteGereUtf8EtWindows1252() {
        byte[] utf8 = "Hélène".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] windows = "Hélène".getBytes(Charset.forName("windows-1252"));

        assertThat(ImportEtudiantsService.lireTexte(utf8)).isEqualTo("Hélène");
        assertThat(ImportEtudiantsService.lireTexte(windows)).isEqualTo("Hélène");
    }

    @Test
    void leModeleSeReimporteSansErreur() {
        ImportResultatDto resultat = service.importer(ImportEtudiantsService.modele());

        assertThat(resultat.erreurs()).isEmpty();
        assertThat(resultat.crees()).isEqualTo(1);
    }
}
