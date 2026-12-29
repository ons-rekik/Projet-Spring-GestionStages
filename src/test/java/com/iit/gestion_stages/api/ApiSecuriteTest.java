package com.iit.gestion_stages.api;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Reunion;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EntrepriseRepository;
import com.iit.gestion_stages.repository.EtapeProgressionRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.ReunionRepository;
import com.iit.gestion_stages.repository.StageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'API de bout en bout : vraies requêtes HTTP, vrais jetons JWT, vraie chaîne de sécurité,
 * base H2 en mémoire. Ils prouvent les règles de rôle (401, 403) et de propriété des données.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:api-securite;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "app.admin.email=admin.test@iit.tn",
        "app.admin.password=admin-test-123",
        "app.jwt.secret=cle-secrete-de-test-uniquement-32-caracteres-minimum-0123456789",
        "app.upload.dir=target/test-uploads"
})
@AutoConfigureMockMvc
@Transactional
class ApiSecuriteTest {

    private static final String MDP = "etudiant123";
    private static final Pattern JETON = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");

    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder encodeur;
    @Autowired private EtudiantRepository etudiantRepository;
    @Autowired private EnseignantRepository enseignantRepository;
    @Autowired private EntrepriseRepository entrepriseRepository;
    @Autowired private StageRepository stageRepository;
    @Autowired private ReunionRepository reunionRepository;
    @Autowired private EtapeProgressionRepository etapeRepository;

    private Etudiant yasmine;
    private Etudiant omar;
    private Enseignant karim;
    private Enseignant sami;
    private Stage stageYasmine;
    private Stage stageOmar;
    private Reunion reunionOmar;

    @BeforeEach
    void preparer() {
        yasmine = etudiant("Yasmine", "Khelifi", "yasmine.khelifi@iit.tn");
        omar = etudiant("Omar", "Ben Salah", "omar@iit.tn");
        karim = enseignant("Karim", "Mansour", "karim@iit.tn");
        sami = enseignant("Sami", "Trabelsi", "sami@iit.tn");
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("TechCorp");
        entreprise = entrepriseRepository.save(entreprise);
        stageYasmine = stage("Sujet Yasmine", yasmine, karim, entreprise);
        stageOmar = stage("Sujet Omar", omar, sami, entreprise);
        Reunion r = new Reunion();
        r.setStage(stageOmar);
        r.setDate(LocalDateTime.of(2027, 2, 16, 10, 0));
        r.setLieu("IIT");
        reunionOmar = reunionRepository.save(r);
        Reunion rYasmine = new Reunion();
        rYasmine.setStage(stageYasmine);
        rYasmine.setDate(LocalDateTime.of(2027, 2, 17, 14, 0));
        rYasmine.setLieu("En ligne");
        reunionRepository.save(rYasmine);
    }

    // ---------- Authentification ----------

    @Test
    void sansJetonUneRouteProtegeeRepond401() throws Exception {
        get("/api/stages", null).andExpect(status().isUnauthorized());
        get("/api/calendrier?debut=2027-02-01T00:00:00&fin=2027-02-28T23:59:59", null).andExpect(status().isUnauthorized());
    }

    @Test
    void unJetonInventeRepond401() throws Exception {
        get("/api/stages", "Bearer ceci-n-est-pas-un-vrai-jeton").andExpect(status().isUnauthorized());
    }

    @Test
    void connexionAvecBonsIdentifiantsDonneUnJeton() throws Exception {
        String reponse = corps(connexion("yasmine.khelifi@iit.tn", MDP).andExpect(status().isOk()).andReturn());

        assertThat(JETON.matcher(reponse).find()).isTrue();
        assertThat(reponse).doesNotContain("motDePasse").doesNotContain("$2");
    }

    @Test
    void connexionAvecUnMauvaisMotDePasseRepond401() throws Exception {
        connexion("yasmine.khelifi@iit.tn", "faux-mot-de-passe").andExpect(status().isUnauthorized());
    }

    @Test
    void moiRenvoieLIdentiteContenueDansLeJeton() throws Exception {
        String reponse = corps(get("/api/auth/moi", jeton("yasmine.khelifi@iit.tn", MDP))
                .andExpect(status().isOk()).andReturn());

        assertThat(reponse).contains("yasmine.khelifi@iit.tn").contains("ETUDIANT");
    }

    // ---------- Rôles ----------

    @Test
    void statistiquesReserveesALAdministration() throws Exception {
        get("/api/statistiques", jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isForbidden());
        get("/api/statistiques", jeton("karim@iit.tn", MDP)).andExpect(status().isForbidden());
        get("/api/statistiques", jetonAdmin()).andExpect(status().isOk());
        get("/api/statistiques/detail", jeton("karim@iit.tn", MDP)).andExpect(status().isForbidden());
        get("/api/statistiques/detail", jetonAdmin()).andExpect(status().isOk());
    }

    @Test
    void unEtudiantNePeutPasCreerNiListerLesEtudiants() throws Exception {
        String jeton = jeton("yasmine.khelifi@iit.tn", MDP);
        envoyer(MockMvcRequestBuilders.post("/api/etudiants"), jeton, "{}").andExpect(status().isForbidden());
        get("/api/etudiants", jeton).andExpect(status().isForbidden());
        get("/api/etudiants/recherche?q=omar", jeton).andExpect(status().isForbidden());
        get("/api/etudiants/filtres", jeton).andExpect(status().isForbidden());
    }

    @Test
    void exportsReservesALAdministration() throws Exception {
        for (String url : new String[]{"/api/export/etudiants.csv", "/api/export/stages.csv", "/api/export/soutenances.csv"}) {
            get(url, jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isForbidden());
            get(url, jeton("karim@iit.tn", MDP)).andExpect(status().isForbidden());
        }
        String csv = corps(get("/api/export/etudiants.csv", jetonAdmin()).andExpect(status().isOk()).andReturn());
        assertThat(csv).contains("Khelifi").contains("Ben Salah");
    }

    @Test
    void importReserveALAdministration() throws Exception {
        MockMultipartFile fichier = new MockMultipartFile("fichier", "e.csv", "text/csv",
                "nom;prenom;email\nJlassi;Amine;amine.jlassi@iit.tn\n".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(MockMvcRequestBuilders.multipart("/api/import/etudiants").file(fichier)
                        .header(HttpHeaders.AUTHORIZATION, jeton("yasmine.khelifi@iit.tn", MDP)))
                .andExpect(status().isForbidden());

        String reponse = corps(mockMvc.perform(MockMvcRequestBuilders.multipart("/api/import/etudiants").file(fichier)
                        .header(HttpHeaders.AUTHORIZATION, jetonAdmin()))
                .andExpect(status().isOk()).andReturn());
        assertThat(reponse).contains("\"crees\":1");
    }

    // ---------- Propriété des données ----------

    @Test
    void unEtudiantNeVoitQueSonPropreStage() throws Exception {
        String reponse = corps(get("/api/stages", jeton("yasmine.khelifi@iit.tn", MDP))
                .andExpect(status().isOk()).andReturn());

        assertThat(reponse).contains("Sujet Yasmine").doesNotContain("Sujet Omar");
    }

    @Test
    void unEtudiantNeLitPasLeStageNiLesReunionsDUnAutre() throws Exception {
        String jeton = jeton("yasmine.khelifi@iit.tn", MDP);

        get("/api/stages/" + stageYasmine.getId(), jeton).andExpect(status().isOk());
        get("/api/stages/" + stageOmar.getId(), jeton).andExpect(status().isForbidden());
        get("/api/stages/" + stageOmar.getId() + "/reunions", jeton).andExpect(status().isForbidden());
        get("/api/reunions/" + reunionOmar.getId(), jeton).andExpect(status().isForbidden());
    }

    @Test
    void seulLEncadrantAccedeAuStageDeSesEtudiants() throws Exception {
        get("/api/stages/" + stageYasmine.getId(), jeton("karim@iit.tn", MDP)).andExpect(status().isOk());
        get("/api/stages/" + stageYasmine.getId(), jeton("sami@iit.tn", MDP)).andExpect(status().isForbidden());
        get("/api/stages/" + stageYasmine.getId() + "/reunions", jeton("sami@iit.tn", MDP)).andExpect(status().isForbidden());
    }

    @Test
    void unEtudiantNePeutPasPlanifierUneReunion() throws Exception {
        String corps = "{\"date\":\"2027-03-01T10:00:00\",\"lieu\":\"IIT\"}";

        envoyer(MockMvcRequestBuilders.post("/api/stages/" + stageYasmine.getId() + "/reunions"),
                jeton("yasmine.khelifi@iit.tn", MDP), corps).andExpect(status().isForbidden());
        envoyer(MockMvcRequestBuilders.post("/api/stages/" + stageYasmine.getId() + "/reunions"),
                jeton("sami@iit.tn", MDP), corps).andExpect(status().isForbidden());
    }

    @Test
    void lAdministrateurAccedeATousLesStages() throws Exception {
        String jeton = jetonAdmin();

        get("/api/stages/" + stageYasmine.getId(), jeton).andExpect(status().isOk());
        get("/api/stages/" + stageOmar.getId(), jeton).andExpect(status().isOk());
        String liste = corps(get("/api/stages", jeton).andExpect(status().isOk()).andReturn());
        assertThat(liste).contains("Sujet Yasmine").contains("Sujet Omar");
    }

    // ---------- Recherche et pagination ----------

    @Test
    void laRechercheDeStagesRespecteLaPropriete() throws Exception {
        String etudiant = corps(get("/api/stages/recherche?q=sujet", jeton("yasmine.khelifi@iit.tn", MDP))
                .andExpect(status().isOk()).andReturn());
        assertThat(etudiant).contains("Sujet Yasmine").doesNotContain("Sujet Omar");

        String enseignant = corps(get("/api/stages/recherche?q=sujet", jeton("sami@iit.tn", MDP))
                .andExpect(status().isOk()).andReturn());
        assertThat(enseignant).contains("Sujet Omar").doesNotContain("Sujet Yasmine");

        String admin = corps(get("/api/stages/recherche?q=sujet", jetonAdmin()).andExpect(status().isOk()).andReturn());
        assertThat(admin).contains("Sujet Omar").contains("Sujet Yasmine").contains("\"totalElements\":2");
    }

    @Test
    void laRechercheDeStagesNePeutPasContournerLaPropriete() throws Exception {
        String reponse = corps(get("/api/stages/recherche?encadrantId=" + sami.getId(), jeton("yasmine.khelifi@iit.tn", MDP))
                .andExpect(status().isOk()).andReturn());

        assertThat(reponse).contains("\"totalElements\":0");
    }

    @Test
    void laRechercheAuthentifieeEstObligatoire() throws Exception {
        get("/api/stages/recherche", null).andExpect(status().isUnauthorized());
        get("/api/etudiants/recherche", null).andExpect(status().isUnauthorized());
    }

    @Test
    void lAdministrateurRechercheEtPagineLesEtudiants() throws Exception {
        String page = corps(get("/api/etudiants/recherche?taille=1&page=2", jetonAdmin())
                .andExpect(status().isOk()).andReturn());
        assertThat(page).contains("\"page\":2").contains("\"taille\":1").contains("\"totalElements\":2")
                .contains("\"totalPages\":2");

        String filtre = corps(get("/api/etudiants/recherche?q=KHELIFI&filiere=genie logiciel", jetonAdmin())
                .andExpect(status().isOk()).andReturn());
        assertThat(filtre).contains("Khelifi").doesNotContain("Ben Salah");
    }

    @Test
    void lesFiltresProposentLesFilieresPresentes() throws Exception {
        String reponse = corps(get("/api/etudiants/filtres", jetonAdmin()).andExpect(status().isOk()).andReturn());

        assertThat(reponse).contains("\"filieres\":[\"Génie logiciel\"]").contains("\"niveaux\":[\"3e année\"]");
    }

    // ---------- Livrable par étape ----------

    @Test
    void unEtudiantTermineUneEtapeEnJoignantUnLien() throws Exception {
        EtapeProgression analyse = etape(stageYasmine, "Analyse");
        String jeton = jeton("yasmine.khelifi@iit.tn", MDP);

        String etape = corps(terminer(stageYasmine, analyse, jeton, "Rapport d'analyse", "https://github.com/yasmine/analyse")
                .andExpect(status().isOk()).andReturn());
        assertThat(etape).contains("\"statut\":\"TERMINEE\"");

        String livrables = corps(get("/api/etapes/" + analyse.getId() + "/livrables", jeton)
                .andExpect(status().isOk()).andReturn());
        assertThat(livrables).contains("Rapport d'analyse").contains("https://github.com/yasmine/analyse")
                .contains("\"etapeTitre\":\"Analyse\"");
        get("/api/etapes/" + analyse.getId() + "/livrables", jeton("karim@iit.tn", MDP)).andExpect(status().isOk());
    }

    @Test
    void personneNeLitLesLivrablesDUneEtapeQuiNeLeConcernePas() throws Exception {
        EtapeProgression etapeOmar = etape(stageOmar, "Analyse");

        get("/api/etapes/" + etapeOmar.getId() + "/livrables", jeton("yasmine.khelifi@iit.tn", MDP))
                .andExpect(status().isForbidden());
        get("/api/etapes/" + etapeOmar.getId() + "/livrables", jeton("karim@iit.tn", MDP))
                .andExpect(status().isForbidden());
        get("/api/etapes/" + etapeOmar.getId() + "/livrables", jeton("sami@iit.tn", MDP)).andExpect(status().isOk());
    }

    @Test
    void unEtudiantNeTerminePasUneEtapeDUnAutreStage() throws Exception {
        EtapeProgression etapeOmar = etape(stageOmar, "Analyse");
        String jeton = jeton("yasmine.khelifi@iit.tn", MDP);

        terminer(stageOmar, etapeOmar, jeton, "Intrus", "https://exemple.tn/x").andExpect(status().isForbidden());
        // son propre stage, mais une étape qui n'est pas la sienne
        terminer(stageYasmine, etapeOmar, jeton, "Intrus", "https://exemple.tn/x").andExpect(status().isNotFound());
        assertThat(etapeRepository.findById(etapeOmar.getId()).orElseThrow().getStatut().name()).isEqualTo("A_FAIRE");
    }

    @Test
    void unEnseignantNeTerminePasUneEtapeALaPlaceDeLEtudiant() throws Exception {
        EtapeProgression analyse = etape(stageYasmine, "Analyse");

        terminer(stageYasmine, analyse, jeton("karim@iit.tn", MDP), "Rapport", "https://exemple.tn/x")
                .andExpect(status().isForbidden());
    }

    @Test
    void terminerExigeUnLienOuUnFichierMaisPasLesDeux() throws Exception {
        EtapeProgression analyse = etape(stageYasmine, "Analyse");
        String jeton = jeton("yasmine.khelifi@iit.tn", MDP);

        terminer(stageYasmine, analyse, jeton, "Rapport", null).andExpect(status().isConflict());
        terminer(stageYasmine, analyse, jeton, "Rapport", "pas-un-lien").andExpect(status().isConflict());
        mockMvc.perform(MockMvcRequestBuilders.multipart("/api/stages/" + stageYasmine.getId() + "/etapes/"
                                + analyse.getId() + "/terminer")
                        .file(new MockMultipartFile("fichier", "rapport.pdf", "application/pdf", new byte[]{1, 2, 3}))
                        .param("lien", "https://exemple.tn/x")
                        .header(HttpHeaders.AUTHORIZATION, jeton))
                .andExpect(status().isConflict());
        assertThat(etapeRepository.findById(analyse.getId()).orElseThrow().getStatut().name()).isEqualTo("A_FAIRE");
    }

    @Test
    void leLivrableDUneEtapeNePermetPasDeTerminerUneAutreParLApi() throws Exception {
        EtapeProgression analyse = etape(stageYasmine, "Analyse");
        EtapeProgression conception = etape(stageYasmine, "Conception");
        String jeton = jeton("yasmine.khelifi@iit.tn", MDP);
        terminer(stageYasmine, analyse, jeton, "Rapport d'analyse", "https://github.com/yasmine/analyse")
                .andExpect(status().isOk());

        envoyer(MockMvcRequestBuilders.put("/api/etapes/" + conception.getId() + "/avancement"), jeton,
                "{\"statut\":\"TERMINEE\"}").andExpect(status().isConflict());
    }

    @Test
    void uneEtapeValideeNeRecoitPlusDeLivrable() throws Exception {
        EtapeProgression analyse = etape(stageYasmine, "Analyse");
        String etudiant = jeton("yasmine.khelifi@iit.tn", MDP);
        terminer(stageYasmine, analyse, etudiant, "Rapport", "https://exemple.tn/x").andExpect(status().isOk());
        envoyer(MockMvcRequestBuilders.put("/api/etapes/" + analyse.getId() + "/validation"),
                jeton("karim@iit.tn", MDP), "{}").andExpect(status().isOk());

        terminer(stageYasmine, analyse, etudiant, "Autre", "https://exemple.tn/y").andExpect(status().isConflict());
    }

    // ---------- Profil et mot de passe ----------

    @Test
    void changerSonMotDePassePuisSeReconnecter() throws Exception {
        String jeton = jeton("omar@iit.tn", MDP);

        envoyer(MockMvcRequestBuilders.put("/api/profil/mot-de-passe"), jeton,
                "{\"ancien\":\"" + MDP + "\",\"nouveau\":\"Nouveau2027ok\"}").andExpect(status().isNoContent());

        connexion("omar@iit.tn", "Nouveau2027ok").andExpect(status().isOk());
        connexion("omar@iit.tn", MDP).andExpect(status().isUnauthorized());
    }

    @Test
    void ancienMotDePasseIncorrectOuNouveauTropCourtSontRefuses() throws Exception {
        String jeton = jeton("yasmine.khelifi@iit.tn", MDP);

        envoyer(MockMvcRequestBuilders.put("/api/profil/mot-de-passe"), jeton,
                "{\"ancien\":\"faux\",\"nouveau\":\"Nouveau2027ok\"}").andExpect(status().isConflict());
        envoyer(MockMvcRequestBuilders.put("/api/profil/mot-de-passe"), jeton,
                "{\"ancien\":\"" + MDP + "\",\"nouveau\":\"abc\"}").andExpect(status().isBadRequest());
    }

    @Test
    void lAdministrateurNePeutPasChangerSonMotDePasseParLApi() throws Exception {
        envoyer(MockMvcRequestBuilders.put("/api/profil/mot-de-passe"), jetonAdmin(),
                "{\"ancien\":\"admin-test-123\",\"nouveau\":\"Autre-mot-de-passe\"}").andExpect(status().isConflict());
    }

    @Test
    void leProfilNeContientJamaisLeMotDePasse() throws Exception {
        String reponse = corps(get("/api/profil", jeton("yasmine.khelifi@iit.tn", MDP))
                .andExpect(status().isOk()).andReturn());

        assertThat(reponse).contains("M-Yasmine").doesNotContain("motDePasse").doesNotContain("$2");
    }

    // ---------- Calendrier ----------

    @Test
    void leCalendrierNeContientQueLesRendezVousDeLaPersonneConnectee() throws Exception {
        String url = "/api/calendrier?debut=2027-02-01T00:00:00&fin=2027-02-28T23:59:59";

        String yasmineCal = corps(get(url, jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isOk()).andReturn());
        assertThat(yasmineCal).contains("En ligne").doesNotContain("\"lieu\":\"IIT\"");

        String adminCal = corps(get(url, jetonAdmin()).andExpect(status().isOk()).andReturn());
        assertThat(adminCal).isEqualTo("[]");
    }

    @Test
    void lExportIcsEstUnFichierDAgenda() throws Exception {
        MvcResult resultat = get("/api/calendrier/export.ics?debut=2027-02-01T00:00:00&fin=2027-02-28T23:59:59",
                jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isOk()).andReturn();

        assertThat(resultat.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION)).contains(".ics");
        assertThat(corps(resultat)).startsWith("BEGIN:VCALENDAR").contains("DTSTART:20270217T140000");
    }

    // ---------- Outils ----------

    // ---------- Journal d'activité, année universitaire, capacité ----------

    @Test
    void leJournalEstReserveALAdministration() throws Exception {
        for (String url : new String[]{"/api/journal", "/api/journal/actions"}) {
            get(url, null).andExpect(status().isUnauthorized());
            get(url, jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isForbidden());
            get(url, jeton("karim@iit.tn", MDP)).andExpect(status().isForbidden());
            get(url, jetonAdmin()).andExpect(status().isOk());
        }
    }

    @Test
    void creerUnStageCalculeLAnneeUniversitaireEtEcritDansLeJournal() throws Exception {
        Etudiant lina = etudiant("Lina", "Gharbi", "lina@iit.tn");
        Long entrepriseId = entrepriseRepository.findAll().get(0).getId();
        String json = "{\"sujet\":\"Sujet Lina\",\"dateDebut\":\"2027-02-15\",\"dateFin\":\"2027-06-30\","
                + "\"etudiantId\":" + lina.getId() + ",\"entrepriseId\":" + entrepriseId + "}";

        String cree = corps(envoyer(MockMvcRequestBuilders.post("/api/stages"), jetonAdmin(), json)
                .andExpect(status().isCreated()).andReturn());

        assertThat(cree).contains("\"anneeUniversitaire\":\"2026/2027\"");
        String journal = corps(get("/api/journal?action=STAGE_CREE", jetonAdmin()).andExpect(status().isOk()).andReturn());
        assertThat(journal).contains("STAGE_CREE").contains("\"stageSujet\":\"Sujet Lina\"")
                .contains("\"etudiantNom\":\"Lina Gharbi\"").contains("Administration");
        String sansFiltre = corps(get("/api/journal?action=ETAPE_VALIDEE", jetonAdmin()).andExpect(status().isOk()).andReturn());
        assertThat(sansFiltre).contains("\"totalElements\":0");

        String bonneAnnee = corps(get("/api/stages/recherche?annee=2026/2027", jetonAdmin()).andReturn());
        assertThat(bonneAnnee).contains("Sujet Lina");
        String autreAnnee = corps(get("/api/stages/recherche?annee=2025/2026", jetonAdmin()).andReturn());
        assertThat(autreAnnee).contains("\"totalElements\":0");
    }

    @Test
    void laChargeDEncadrementEstExposeeAuxAdminsEtEnseignants() throws Exception {
        stageOmar.setStatut(com.iit.gestion_stages.entity.enums.StatutStage.EN_COURS);
        stageRepository.save(stageOmar);
        sami.setCapaciteMax(4);
        enseignantRepository.save(sami);

        String reponse = corps(get("/api/enseignants/charges", jetonAdmin()).andExpect(status().isOk()).andReturn());

        assertThat(reponse).contains("\"charge\":1").contains("\"capaciteMax\":4").contains("\"capaciteMax\":10");
        get("/api/enseignants/charges", jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isForbidden());
    }

    // ---------- Évaluation et messagerie ----------

    @Test
    void lEvaluationEstSaisieParLAdminEtLueParLesActeursDuStage() throws Exception {
        stageOmar.setStatut(com.iit.gestion_stages.entity.enums.StatutStage.SOUTENU);
        stageRepository.save(stageOmar);
        String json = "{\"note\":16.5,\"appreciation\":\"Excellent stage\"}";
        String url = "/api/stages/" + stageOmar.getId() + "/evaluation";

        envoyer(MockMvcRequestBuilders.put(url), jeton("omar@iit.tn", MDP), json).andExpect(status().isForbidden());
        envoyer(MockMvcRequestBuilders.put(url), jeton("sami@iit.tn", MDP), json).andExpect(status().isForbidden());
        envoyer(MockMvcRequestBuilders.put(url), jetonAdmin(), "{\"note\":25}").andExpect(status().isBadRequest());
        envoyer(MockMvcRequestBuilders.put(url), jetonAdmin(), json).andExpect(status().isOk());

        String lue = corps(get(url, jeton("omar@iit.tn", MDP)).andExpect(status().isOk()).andReturn());
        assertThat(lue).contains("16.5").contains("Excellent stage");
        get(url, jeton("sami@iit.tn", MDP)).andExpect(status().isOk());
        get(url, jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isForbidden());
        get(url, jeton("karim@iit.tn", MDP)).andExpect(status().isForbidden());
        assertThat(corps(get("/api/stages/" + stageOmar.getId(), jetonAdmin()).andReturn())).contains("VALIDE");
    }

    @Test
    void evaluerUnStageNonSoutenuRepond409() throws Exception {
        envoyer(MockMvcRequestBuilders.put("/api/stages/" + stageOmar.getId() + "/evaluation"), jetonAdmin(),
                "{\"note\":12}").andExpect(status().isConflict());
        get("/api/stages/" + stageOmar.getId() + "/evaluation", jetonAdmin()).andExpect(status().isNotFound());
    }

    @Test
    void laMessagerieNeConcerneQueLEtudiantEtSonEncadrant() throws Exception {
        String url = "/api/stages/" + stageOmar.getId() + "/messages";
        String json = "{\"contenu\":\"Bonjour monsieur\"}";

        envoyer(MockMvcRequestBuilders.post(url), jeton("omar@iit.tn", MDP), json).andExpect(status().isCreated());
        envoyer(MockMvcRequestBuilders.post(url), jeton("yasmine.khelifi@iit.tn", MDP), json).andExpect(status().isForbidden());
        envoyer(MockMvcRequestBuilders.post(url), jeton("karim@iit.tn", MDP), json).andExpect(status().isForbidden());
        envoyer(MockMvcRequestBuilders.post(url), jetonAdmin(), json).andExpect(status().isForbidden());
        envoyer(MockMvcRequestBuilders.post(url), jeton("omar@iit.tn", MDP), "{\"contenu\":\"   \"}").andExpect(status().isBadRequest());

        assertThat(corps(get(url, jeton("sami@iit.tn", MDP)).andExpect(status().isOk()).andReturn())).contains("Bonjour monsieur");
        assertThat(corps(get(url, jetonAdmin()).andExpect(status().isOk()).andReturn())).contains("Bonjour monsieur");
        get(url, jeton("yasmine.khelifi@iit.tn", MDP)).andExpect(status().isForbidden());
        get(url, null).andExpect(status().isUnauthorized());
    }

    @Test
    void lesMessagesNonLusSontComptesPuisMarquesCommeLus() throws Exception {
        String url = "/api/stages/" + stageOmar.getId() + "/messages";
        envoyer(MockMvcRequestBuilders.post(url), jeton("omar@iit.tn", MDP), "{\"contenu\":\"Question\"}").andExpect(status().isCreated());

        String avant = corps(get("/api/messages/non-lus", jeton("sami@iit.tn", MDP)).andExpect(status().isOk()).andReturn());
        assertThat(avant).contains("\"total\":1");
        assertThat(corps(get("/api/messages/non-lus", jeton("omar@iit.tn", MDP)).andReturn())).contains("\"total\":0");

        mockMvc.perform(MockMvcRequestBuilders.put(url + "/lus")
                .header(HttpHeaders.AUTHORIZATION, jeton("sami@iit.tn", MDP))).andExpect(status().isNoContent());
        mockMvc.perform(MockMvcRequestBuilders.put(url + "/lus")
                .header(HttpHeaders.AUTHORIZATION, jeton("yasmine.khelifi@iit.tn", MDP))).andExpect(status().isForbidden());

        assertThat(corps(get("/api/messages/non-lus", jeton("sami@iit.tn", MDP)).andReturn())).contains("\"total\":0");
    }

    private ResultActions get(String url, String jeton) throws Exception {
        MockHttpServletRequestBuilder requete = MockMvcRequestBuilders.get(url);
        if (jeton != null) {
            requete.header(HttpHeaders.AUTHORIZATION, jeton);
        }
        return mockMvc.perform(requete);
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String json) throws Exception {
        return mockMvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions terminer(Stage stage, EtapeProgression etape, String jeton, String titre, String lien)
            throws Exception {
        var requete = MockMvcRequestBuilders
                .multipart("/api/stages/" + stage.getId() + "/etapes/" + etape.getId() + "/terminer")
                .param("titre", titre)
                .header(HttpHeaders.AUTHORIZATION, jeton);
        if (lien != null) {
            requete.param("lien", lien);
        }
        return mockMvc.perform(requete);
    }

    private EtapeProgression etape(Stage stage, String titre) {
        EtapeProgression e = new EtapeProgression();
        e.setStage(stage);
        e.setTitre(titre);
        return etapeRepository.save(e);
    }

    private ResultActions connexion(String email, String motDePasse) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/connexion")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"motDePasse\":\"" + motDePasse + "\"}"));
    }

    private String jeton(String email, String motDePasse) throws Exception {
        String reponse = corps(connexion(email, motDePasse).andExpect(status().isOk()).andReturn());
        Matcher m = JETON.matcher(reponse);
        assertThat(m.find()).as("la réponse de connexion contient un jeton").isTrue();
        return "Bearer " + m.group(1);
    }

    private String jetonAdmin() throws Exception {
        return jeton("admin.test@iit.tn", "admin-test-123");
    }

    private String corps(MvcResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private Etudiant etudiant(String prenom, String nom, String email) {
        Etudiant e = new Etudiant();
        e.setPrenom(prenom);
        e.setNom(nom);
        e.setEmail(email);
        e.setMotDePasse(encodeur.encode(MDP));
        e.setMatricule("M-" + prenom);
        e.setFiliere("Génie logiciel");
        e.setNiveau("3e année");
        return etudiantRepository.save(e);
    }

    private Enseignant enseignant(String prenom, String nom, String email) {
        Enseignant e = new Enseignant();
        e.setPrenom(prenom);
        e.setNom(nom);
        e.setEmail(email);
        e.setMotDePasse(encodeur.encode(MDP));
        return enseignantRepository.save(e);
    }

    private Stage stage(String sujet, Etudiant etudiant, Enseignant encadrant, Entreprise entreprise) {
        Stage s = new Stage();
        s.setSujet(sujet);
        s.setEtudiant(etudiant);
        s.setEncadrant(encadrant);
        s.setEntreprise(entreprise);
        return stageRepository.save(s);
    }
}
