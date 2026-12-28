package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.AffectationDto;
import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.PageDto;
import com.iit.gestion_stages.dto.StageCreateDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.dto.StatutStageDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Entreprise;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EntrepriseRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StageService {

    private final StageRepository stageRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final DemandeEncadrementRepository demandeRepository;
    private final SoutenanceRepository soutenanceRepository;
    private final NotificationService notificationService;

    /** Journal d'activité (facultatif : absent dans les tests qui construisent le service à la main). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private JournalActivite journal;

    private void journaliser(String action, Long stageId, String description) {
        JournalActivite.noter(journal, action, stageId, description);
    }

    public List<StageDto> lister() {
        return stageRepository.findAll().stream().map(DtoMapper::toDto).toList();
    }

    public List<StageDto> listerParStatut(StatutStage statut) {
        return stageRepository.findByStatut(statut).stream().map(DtoMapper::toDto).toList();
    }

    public List<StageDto> listerParEtudiant(Long etudiantId) {
        return stageRepository.findByEtudiantId(etudiantId).stream().map(DtoMapper::toDto).toList();
    }

    public List<StageDto> listerParEncadrant(Long enseignantId) {
        return stageRepository.findByEncadrantId(enseignantId).stream().map(DtoMapper::toDto).toList();
    }

    public List<StageDto> listerSansEncadrant() {
        return stageRepository.findByEncadrantIsNull().stream().map(DtoMapper::toDto).toList();
    }

    /**
     * Recherche paginée. {@code etudiantId} ou {@code encadrantPortee} limitent la recherche aux stages
     * de la personne connectée (aucun des deux : tous les stages, réservé à l'administration).
     */
    public PageDto<StageDto> rechercher(Long etudiantId, Long encadrantPortee, String recherche, StatutStage statut,
                                        Long encadrantId, boolean sansEncadrant, String annee, int page, int taille) {
        List<StageDto> base = etudiantId != null ? listerParEtudiant(etudiantId)
                : encadrantPortee != null ? listerParEncadrant(encadrantPortee)
                : lister();
        return PageDto.de(Recherche.stages(base, recherche, statut, encadrantId, sansEncadrant, annee), page, taille);
    }

    public StageDto obtenir(Long id) {
        return DtoMapper.toDto(trouver(id));
    }

    @Transactional
    public StageDto creer(StageCreateDto dto) {
        verifierDates(dto);
        verifierEtudiantSansStage(dto.etudiantId(), null);
        Stage stage = new Stage();
        appliquer(dto, stage);
        Stage enregistre = stageRepository.save(stage);
        journaliser(JournalActivite.STAGE_CREE, enregistre.getId(), "Stage « " + enregistre.getSujet() + " » créé pour "
                + nomComplet(enregistre.getEtudiant()));
        return DtoMapper.toDto(enregistre);
    }

    @Transactional
    public StageDto modifier(Long id, StageCreateDto dto) {
        verifierDates(dto);
        Stage stage = trouver(id);
        verifierEtudiantSansStage(dto.etudiantId(), id);
        appliquer(dto, stage);
        Stage enregistre = stageRepository.save(stage);
        journaliser(JournalActivite.STAGE_MODIFIE, id, "Stage « " + enregistre.getSujet() + " » modifié");
        return DtoMapper.toDto(enregistre);
    }

    @Transactional
    public StageDto affecterEncadrant(Long stageId, AffectationDto dto) {
        Stage stage = trouver(stageId);
        Enseignant enseignant = enseignantRepository.findById(dto.enseignantId())
                .orElseThrow(() -> new ResourceNotFoundException("Enseignant", dto.enseignantId()));
        CapaciteEncadrement.verifier(stageRepository, enseignant, stage);
        stage.setEncadrant(enseignant);
        annulerDemandesOuvertes(stageId);
        // Règle métier : un stage en attente démarre dès qu'un encadrant lui est affecté.
        if (stage.getStatut() == StatutStage.EN_ATTENTE) {
            stage.setStatut(StatutStage.EN_COURS);
        }
        journaliser(JournalActivite.ENCADRANT_AFFECTE, stageId, "Encadrant « " + enseignant.getPrenom() + " "
                + enseignant.getNom() + " » affecté au stage « " + stage.getSujet() + " »");
        return DtoMapper.toDto(stageRepository.save(stage));
    }

    @Transactional
    public StageDto changerStatut(Long stageId, StatutStageDto dto) {
        Stage stage = trouver(stageId);
        if (dto.statut() != StatutStage.EN_ATTENTE && stage.getEncadrant() == null) {
            throw new BusinessException("Impossible de changer le statut : aucun encadrant n'est affecté à ce stage");
        }
        StatutStage ancien = stage.getStatut();
        stage.setStatut(dto.statut());
        journaliser(JournalActivite.STATUT_CHANGE, stageId, "Statut du stage « " + stage.getSujet() + " » : "
                + ancien + " → " + dto.statut());
        return DtoMapper.toDto(stageRepository.save(stage));
    }

    @Transactional
    public void supprimer(Long id) {
        Stage stage = trouver(id);
        journaliser(JournalActivite.STAGE_SUPPRIME, id, "Stage « " + stage.getSujet() + " » de "
                + nomComplet(stage.getEtudiant()) + " supprimé");
        // Les demandes d'encadrement et la soutenance référencent le stage : on les retire d'abord.
        demandeRepository.deleteAll(demandeRepository.findByStageIdOrderByTourAscOrdreAsc(id));
        soutenanceRepository.findByStageId(id).ifPresent(soutenanceRepository::delete);
        stageRepository.delete(stage);
    }

    /** L'encadrant signale que le stage est prêt pour la soutenance : l'administration est notifiée. */
    @Transactional
    public StageDto declarerPretSoutenance(Long stageId) {
        Stage stage = trouver(stageId);
        if (stage.getEncadrant() == null) {
            throw new BusinessException("Ce stage n'a pas d'encadrant");
        }
        if (stage.getStatut() != StatutStage.EN_COURS) {
            throw new BusinessException("Seul un stage en cours peut être déclaré prêt pour la soutenance (statut actuel : "
                    + stage.getStatut() + ")");
        }
        stage.setStatut(StatutStage.TERMINE);
        Stage enregistre = stageRepository.save(stage);
        journaliser(JournalActivite.PRET_SOUTENANCE, stageId, "Stage « " + stage.getSujet() + " » déclaré prêt pour la soutenance");
        notificationService.notifierRole(TypeNotification.STAGE_PRET_SOUTENANCE,
                "Le stage « " + stage.getSujet() + " » de " + nomComplet(stage.getEtudiant())
                        + " est prêt pour la soutenance. Merci de planifier la date.",
                Role.ADMIN, stageId);
        return DtoMapper.toDto(enregistre);
    }

    /**
     * Signale que la soutenance a eu lieu : l'administration et l'étudiant sont notifiés.
     * Réservé à l'administration (contrôleur REST) et possible seulement une fois la date de soutenance passée.
     */
    @Transactional
    public StageDto marquerSoutenu(Long stageId) {
        Stage stage = trouver(stageId);
        if (stage.getStatut() != StatutStage.TERMINE) {
            throw new BusinessException("Seul un stage prêt pour la soutenance peut être marqué comme soutenu (statut actuel : "
                    + stage.getStatut() + ")");
        }
        Soutenance soutenance = soutenanceRepository.findByStageId(stageId)
                .orElseThrow(() -> new BusinessException("Aucune soutenance n'est planifiée pour ce stage"));
        if (soutenance.getDateHeure().isAfter(LocalDateTime.now())) {
            throw new BusinessException("La soutenance n'a pas encore eu lieu : elle est prévue le "
                    + soutenance.getDateHeure().format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")));
        }
        stage.setStatut(StatutStage.SOUTENU);
        Stage enregistre = stageRepository.save(stage);
        journaliser(JournalActivite.STAGE_SOUTENU, stageId, "Soutenance du stage « " + stage.getSujet() + " » effectuée");
        String message = "La soutenance du stage « " + stage.getSujet() + " » de "
                + nomComplet(stage.getEtudiant()) + " a eu lieu.";
        notificationService.notifierRole(TypeNotification.STAGE_SOUTENU, message, Role.ADMIN, stageId);
        notificationService.notifierUtilisateur(TypeNotification.STAGE_SOUTENU, message,
                stage.getEtudiant().getId(), stageId);
        return DtoMapper.toDto(enregistre);
    }

    private void annulerDemandesOuvertes(Long stageId) {
        for (DemandeEncadrement d : demandeRepository.findByStageIdAndStatutIn(stageId,
                List.of(StatutDemande.EN_FILE, StatutDemande.EN_ATTENTE))) {
            d.setStatut(StatutDemande.ANNULEE);
            demandeRepository.save(d);
        }
    }

    private String nomComplet(Etudiant etudiant) {
        return etudiant.getPrenom() + " " + etudiant.getNom();
    }

    private Stage trouver(Long id) {
        return stageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", id));
    }

    private void verifierDates(StageCreateDto dto) {
        if (dto.dateDebut() != null && dto.dateFin() != null && dto.dateFin().isBefore(dto.dateDebut())) {
            throw new BusinessException("La date de fin doit être postérieure à la date de début");
        }
    }

    /** Règle métier : un étudiant n'a qu'un seul stage (il faut supprimer l'ancien pour en créer un autre). */
    private void verifierEtudiantSansStage(Long etudiantId, Long stageIgnoreId) {
        boolean dejaUnStage = stageRepository.findByEtudiantId(etudiantId).stream()
                .anyMatch(s -> !s.getId().equals(stageIgnoreId));
        if (dejaUnStage) {
            throw new BusinessException("Cet étudiant a déjà un stage : supprimez-le avant d'en créer un autre");
        }
    }

    private void appliquer(StageCreateDto dto, Stage stage) {
        Etudiant etudiant = etudiantRepository.findById(dto.etudiantId())
                .orElseThrow(() -> new ResourceNotFoundException("Étudiant", dto.etudiantId()));
        Entreprise entreprise = entrepriseRepository.findById(dto.entrepriseId())
                .orElseThrow(() -> new ResourceNotFoundException("Entreprise", dto.entrepriseId()));
        stage.setSujet(dto.sujet());
        stage.setDateDebut(dto.dateDebut());
        stage.setDateFin(dto.dateFin());
        stage.setAnneeUniversitaire(AnneeUniversitaire.depuis(dto.dateDebut()));
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
    }
}
