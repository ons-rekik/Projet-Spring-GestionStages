package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.AffectationDto;
import com.iit.gestion_stages.dto.DemandeEncadrementDto;
import com.iit.gestion_stages.dto.ProposerEncadrantsDto;
import com.iit.gestion_stages.dto.ReponseDemandeDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Historique;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.HistoriqueRepository;
import com.iit.gestion_stages.repository.NotificationRepository;
import com.iit.gestion_stages.repository.StageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Capacité d'encadrement (F2), année universitaire (F8) et journal d'activité (F9). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class CapaciteEtJournalTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired private DemandeEncadrementRepository demandeRepository;
    @Autowired private StageRepository stageRepository;
    @Autowired private EnseignantRepository enseignantRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private HistoriqueRepository historiqueRepository;

    private DemandeEncadrementService demandes;
    private int compteur;

    @BeforeEach
    void preparer() {
        demandes = new DemandeEncadrementService(demandeRepository, stageRepository, enseignantRepository,
                new NotificationService(notificationRepository));
    }

    // ---------- F8 : année universitaire ----------

    @Test
    void lAnneeUniversitaireVaDeSeptembreAAout() {
        assertThat(AnneeUniversitaire.depuis(LocalDate.of(2027, 2, 15))).isEqualTo("2026/2027");
        assertThat(AnneeUniversitaire.depuis(LocalDate.of(2026, 9, 1))).isEqualTo("2026/2027");
        assertThat(AnneeUniversitaire.depuis(LocalDate.of(2026, 8, 31))).isEqualTo("2025/2026");
        assertThat(AnneeUniversitaire.depuis(LocalDate.of(2026, 12, 31))).isEqualTo("2026/2027");
        assertThat(AnneeUniversitaire.depuis(null)).isNull();
    }

    // ---------- F2 : capacité ----------

    @Test
    void parDefautLaCapaciteEstDeDix() {
        assertThat(CapaciteEncadrement.capaciteDe(enseignant(null))).isEqualTo(10);
        assertThat(CapaciteEncadrement.capaciteDe(enseignant(3))).isEqualTo(3);
    }

    @Test
    void unEnseignantAuMaximumNePeutPlusAccepterUnStage() {
        Enseignant sature = enseignant(1);
        stageEnCours(sature);
        Stage nouveau = stage(null, StatutStage.EN_ATTENTE);
        Enseignant autre = enseignant(null);
        List<DemandeEncadrementDto> demandesTour = demandes.proposer(nouveau.getId(),
                new ProposerEncadrantsDto(List.of(sature.getId(), autre.getId()), null));

        assertThatThrownBy(() -> demandes.accepter(demandesTour.get(0).id(), new ReponseDemandeDto(sature.getId(), null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("capacité d'encadrement (1 stagiaires)");
        assertThat(stageRepository.findById(nouveau.getId()).orElseThrow().getEncadrant()).isNull();
    }

    @Test
    void sousLaCapaciteLAcceptationFonctionne() {
        Enseignant libre = enseignant(2);
        stageEnCours(libre);
        Stage nouveau = stage(null, StatutStage.EN_ATTENTE);
        Enseignant autre = enseignant(null);
        List<DemandeEncadrementDto> demandesTour = demandes.proposer(nouveau.getId(),
                new ProposerEncadrantsDto(List.of(libre.getId(), autre.getId()), null));

        demandes.accepter(demandesTour.get(0).id(), new ReponseDemandeDto(libre.getId(), null));

        assertThat(stageRepository.findById(nouveau.getId()).orElseThrow().getEncadrant().getId()).isEqualTo(libre.getId());
    }

    @Test
    void lAffectationDirecteRespecteAussiLaCapacite() {
        Enseignant sature = enseignant(1);
        stageEnCours(sature);
        Stage nouveau = stage(null, StatutStage.EN_ATTENTE);
        StageService stageService = new StageService(stageRepository, null, enseignantRepository, null,
                demandeRepository, null, new NotificationService(notificationRepository));

        assertThatThrownBy(() -> stageService.affecterEncadrant(nouveau.getId(), new AffectationDto(sature.getId())))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("capacité d'encadrement");
    }

    @Test
    void seulsLesStagesEnCoursEtTerminesComptentDansLaCharge() {
        Enseignant e = enseignant(10);
        stage(e, StatutStage.EN_COURS);
        stage(e, StatutStage.TERMINE);
        stage(e, StatutStage.EN_ATTENTE);
        stage(e, StatutStage.SOUTENU);

        assertThat(CapaciteEncadrement.charge(stageRepository, e.getId())).isEqualTo(2);
    }

    // ---------- F9 : journal ----------

    @Test
    void leJournalEnregistreLActionEtTronqueLesLongsTextes() {
        JournalActivite journal = new JournalActivite(historiqueRepository);

        journal.enregistrer(JournalActivite.STAGE_CREE, 42L, "x".repeat(900));

        Historique h = historiqueRepository.findByStageIdOrderByDateDesc(42L).get(0);
        assertThat(h.getAction()).isEqualTo("STAGE_CREE");
        assertThat(h.getDescription()).hasSize(500).endsWith("…");
        assertThat(h.getActeurRole()).isNull();
        assertThat(h.getDate()).isNotNull();
    }

    @Test
    void sansJournalBranchePasDErreur() {
        JournalActivite.noter(null, JournalActivite.STAGE_CREE, 1L, "rien");
    }

    @Test
    void lesActionsDesDemandesSontJournalisees() {
        Stage stage = stage(null, StatutStage.EN_ATTENTE);
        Enseignant a = enseignant(null);
        Enseignant b = enseignant(null);
        DemandeEncadrementService avecJournal = new DemandeEncadrementService(demandeRepository, stageRepository,
                enseignantRepository, new NotificationService(notificationRepository));
        org.springframework.test.util.ReflectionTestUtils.setField(avecJournal, "journal",
                new JournalActivite(historiqueRepository));

        List<DemandeEncadrementDto> tour = avecJournal.proposer(stage.getId(),
                new ProposerEncadrantsDto(List.of(a.getId(), b.getId()), null));
        avecJournal.refuser(tour.get(0).id(), new ReponseDemandeDto(a.getId(), null));
        avecJournal.accepter(tour.get(1).id(), new ReponseDemandeDto(b.getId(), null));

        assertThat(historiqueRepository.findByStageIdOrderByDateDesc(stage.getId()))
                .extracting(Historique::getAction)
                .containsExactlyInAnyOrder(JournalActivite.ENCADRANTS_PROPOSES,
                        JournalActivite.ENCADREMENT_REFUSE, JournalActivite.ENCADREMENT_ACCEPTE);
    }

    // ---------- Données ----------

    private Enseignant enseignant(Integer capacite) {
        int n = ++compteur;
        Enseignant e = new Enseignant();
        e.setNom("Nom" + n);
        e.setPrenom("Prenom" + n);
        e.setEmail("ens" + n + "@iit.tn");
        e.setMotDePasse("secret");
        e.setCapaciteMax(capacite);
        em.persist(e);
        return e;
    }

    private void stageEnCours(Enseignant encadrant) {
        stage(encadrant, StatutStage.EN_COURS);
    }

    private Stage stage(Enseignant encadrant, StatutStage statut) {
        int n = ++compteur;
        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Etu" + n);
        etudiant.setPrenom("Prenom" + n);
        etudiant.setEmail("etu" + n + "@iit.tn");
        etudiant.setMotDePasse("secret");
        etudiant.setMatricule("M" + n);
        em.persist(etudiant);
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Entreprise " + n);
        em.persist(entreprise);
        Stage stage = new Stage();
        stage.setSujet("Sujet " + n);
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        stage.setEncadrant(encadrant);
        stage.setStatut(statut);
        em.persist(stage);
        return stage;
    }
}
