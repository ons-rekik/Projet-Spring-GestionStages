package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.EtudiantDto;
import com.iit.gestion_stages.dto.PageDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutStage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Recherche, filtres et pagination en mémoire (F6). */
class RechercheTest {

    private static StageDto stage(long id, String sujet, String etudiant, Long encId, String enc, String entreprise,
                                  StatutStage statut) {
        return new StageDto(id, sujet, null, null, statut, id + 100, etudiant, encId, enc, 1L, entreprise, null);
    }

    private static EtudiantDto etudiant(long id, String nom, String prenom, String filiere, String niveau) {
        return new EtudiantDto(id, nom, prenom, prenom.toLowerCase() + "@iit.tn", Role.ETUDIANT, "M" + id, filiere, niveau);
    }

    private final List<StageDto> stages = List.of(
            stage(1, "Plateforme de suivi", "Yasmine Khelifi", 7L, "Karim Mansour", "TechCorp", StatutStage.EN_COURS),
            stage(2, "API de paiement", "Omar Ben Salah", 10L, "Sami Trabelsi", "Sfax Digital", StatutStage.EN_COURS),
            stage(3, "Tableau de bord BI", "Lina Gharbi", 7L, "Karim Mansour", "DataSud", StatutStage.TERMINE),
            stage(4, "Détection de fraude", "Élise Jlassi", null, null, "FinTech", StatutStage.EN_ATTENTE));

    private final List<EtudiantDto> etudiants = List.of(
            etudiant(1, "Khelifi", "Yasmine", "Génie logiciel", "3e année"),
            etudiant(2, "Ben Salah", "Omar", "Génie logiciel", "3e année"),
            etudiant(3, "Gharbi", "Lina", "Data science", "3e année"),
            etudiant(4, "Ben Ali", "Sara", "Réseaux", "2e année"));

    @Test
    void laRechercheIgnoreCasseEtAccents() {
        assertThat(Recherche.stages(stages, "ELISE", null, null, false, null)).extracting(StageDto::id).containsExactly(4L);
        assertThat(Recherche.stages(stages, "detection", null, null, false, null)).extracting(StageDto::id).containsExactly(4L);
    }

    @Test
    void laRechercheAccepteLePrenomEtLeNomDansLeBonOuLeMauvaisOrdre() {
        assertThat(Recherche.etudiants(etudiants, "yasmine khelifi", null, null)).hasSize(1);
        assertThat(Recherche.etudiants(etudiants, "khelifi yasmine", null, null)).hasSize(1);
        assertThat(Recherche.etudiants(etudiants, "khelifi omar", null, null)).isEmpty();
    }

    @Test
    void uneRechercheVideNeFiltreRien() {
        assertThat(Recherche.stages(stages, "  ", null, null, false, null)).hasSize(4);
        assertThat(Recherche.etudiants(etudiants, null, null, null)).hasSize(4);
    }

    @Test
    void laRechercheDeStagesPorteSurSujetEtudiantEncadrantEtEntreprise() {
        assertThat(Recherche.stages(stages, "paiement", null, null, false, null)).extracting(StageDto::id).containsExactly(2L);
        assertThat(Recherche.stages(stages, "gharbi", null, null, false, null)).extracting(StageDto::id).containsExactly(3L);
        assertThat(Recherche.stages(stages, "trabelsi", null, null, false, null)).extracting(StageDto::id).containsExactly(2L);
        assertThat(Recherche.stages(stages, "datasud", null, null, false, null)).extracting(StageDto::id).containsExactly(3L);
    }

    @Test
    void lesFiltresDeStagesSeCombinent() {
        assertThat(Recherche.stages(stages, null, StatutStage.EN_COURS, null, false, null))
                .extracting(StageDto::id).containsExactly(2L, 1L);
        assertThat(Recherche.stages(stages, null, StatutStage.EN_COURS, 7L, false, null))
                .extracting(StageDto::id).containsExactly(1L);
        assertThat(Recherche.stages(stages, "plateforme", StatutStage.TERMINE, null, false, null)).isEmpty();
        assertThat(Recherche.stages(stages, null, null, null, true, null)).extracting(StageDto::id).containsExactly(4L);
    }

    @Test
    void lesStagesLesPlusRecentsViennentEnPremier() {
        assertThat(Recherche.stages(stages, null, null, null, false, null))
                .extracting(StageDto::id).containsExactly(4L, 3L, 2L, 1L);
    }

    @Test
    void lesFiltresFiliereEtNiveauIgnorentCasseEtAccents() {
        assertThat(Recherche.etudiants(etudiants, null, "genie logiciel", null)).extracting(EtudiantDto::id)
                .containsExactly(2L, 1L);
        assertThat(Recherche.etudiants(etudiants, null, null, "2E ANNÉE")).extracting(EtudiantDto::id)
                .containsExactly(4L);
        assertThat(Recherche.etudiants(etudiants, "salah", "Réseaux", null)).isEmpty();
    }

    @Test
    void lesEtudiantsSontTriesParNomPuisPrenom() {
        assertThat(Recherche.etudiants(etudiants, null, null, null)).extracting(EtudiantDto::nom)
                .containsExactly("Ben Ali", "Ben Salah", "Gharbi", "Khelifi");
    }

    @Test
    void laPaginationDecoupeEtCompte() {
        List<Integer> nombres = new ArrayList<>();
        for (int i = 1; i <= 25; i++) {
            nombres.add(i);
        }

        PageDto<Integer> p1 = PageDto.de(nombres, 1, 10);
        PageDto<Integer> p3 = PageDto.de(nombres, 3, 10);

        assertThat(p1.contenu()).hasSize(10).first().isEqualTo(1);
        assertThat(p1.totalElements()).isEqualTo(25);
        assertThat(p1.totalPages()).isEqualTo(3);
        assertThat(p3.contenu()).containsExactly(21, 22, 23, 24, 25);
    }

    @Test
    void unePageHorsLimitesEstRamenee() {
        List<Integer> nombres = List.of(1, 2, 3, 4, 5);

        assertThat(PageDto.de(nombres, 99, 2).page()).isEqualTo(3);
        assertThat(PageDto.de(nombres, 99, 2).contenu()).containsExactly(5);
        assertThat(PageDto.de(nombres, -4, 2).page()).isEqualTo(1);
        assertThat(PageDto.de(nombres, 1, 0).taille()).isEqualTo(PageDto.TAILLE_PAR_DEFAUT);
        assertThat(PageDto.de(nombres, 1, 5000).taille()).isEqualTo(PageDto.TAILLE_MAX);
    }

    @Test
    void uneListeVideDonneUnePageVide() {
        PageDto<Integer> page = PageDto.de(List.of(), 1, 10);

        assertThat(page.contenu()).isEmpty();
        assertThat(page.totalElements()).isZero();
        assertThat(page.totalPages()).isZero();
        assertThat(page.page()).isEqualTo(1);
    }

    @Test
    void lAnneeUniversitaireFiltreLesStages() {
        List<StageDto> avecAnnee = List.of(
                new StageDto(1L, "A", null, null, StatutStage.EN_COURS, 1L, "E1", null, null, 1L, "X", "2025/2026"),
                new StageDto(2L, "B", null, null, StatutStage.EN_COURS, 2L, "E2", null, null, 1L, "X", "2026/2027"),
                new StageDto(3L, "C", null, null, StatutStage.EN_COURS, 3L, "E3", null, null, 1L, "X", null));

        assertThat(Recherche.stages(avecAnnee, null, null, null, false, "2026/2027")).extracting(StageDto::id).containsExactly(2L);
        assertThat(Recherche.stages(avecAnnee, null, null, null, false, " ")).hasSize(3);
        assertThat(Recherche.stages(avecAnnee, null, null, null, false, null)).hasSize(3);
    }
}
