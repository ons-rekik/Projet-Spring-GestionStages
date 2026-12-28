package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.AvancementDto;
import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.EtapeCreateDto;
import com.iit.gestion_stages.dto.EtapeDto;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutEtape;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.EtapeProgressionRepository;
import com.iit.gestion_stages.repository.StageRepository;
import com.iit.gestion_stages.dto.CorrectionDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Observation;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.repository.LivrableRepository;
import com.iit.gestion_stages.repository.ObservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EtapeService {

    private final EtapeProgressionRepository etapeRepository;
    private final StageRepository stageRepository;
    private final ObservationRepository observationRepository;
    private final NotificationService notificationService;
    private final LivrableRepository livrableRepository;

    /** Journal d'activité (facultatif : absent dans les tests qui construisent le service à la main). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private JournalActivite journal;

    private void journaliser(String action, Long stageId, String description) {
        JournalActivite.noter(journal, action, stageId, description);
    }

    public List<EtapeDto> listerParStage(Long stageId) {
        if (!stageRepository.existsById(stageId)) {
            throw new ResourceNotFoundException("Stage", stageId);
        }
        return etapeRepository.findByStageId(stageId).stream().map(DtoMapper::toDto).toList();
    }

    @Transactional
    public EtapeDto creer(Long stageId, EtapeCreateDto dto) {
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
        EtapeProgression etape = new EtapeProgression();
        etape.setStage(stage);
        etape.setTitre(dto.titre());
        etape.setDescription(dto.description());
        return DtoMapper.toDto(etapeRepository.save(etape));
    }

    @Transactional
    public EtapeDto declarerAvancement(Long etapeId, AvancementDto dto) {
        EtapeProgression etape = trouver(etapeId);
        if (etape.isValidee()) {
            throw new BusinessException("Cette étape est déjà validée par l'encadrant : modification impossible");
        }
        if (dto.statut() == StatutEtape.VALIDEE) {
            throw new BusinessException("Seul l'enseignant encadrant peut valider une étape");
        }
        if (dto.statut() == StatutEtape.TERMINEE && livrableRepository.findByEtapeId(etapeId).isEmpty()) {
            throw new BusinessException("Déposez au moins un livrable (fichier ou lien) pour cette étape "
                    + "avant de la déclarer terminée");
        }
        etape.setStatut(dto.statut());
        return DtoMapper.toDto(etapeRepository.save(etape));
    }

    @Transactional
    public EtapeDto valider(Long etapeId) {
        EtapeProgression etape = trouver(etapeId);
        if (etape.isValidee()) {
            throw new BusinessException("Cette étape est déjà validée");
        }
        if (etape.getStatut() != StatutEtape.TERMINEE) {
            throw new BusinessException("Seule une étape terminée peut être validée");
        }
        etape.setStatut(StatutEtape.VALIDEE);
        etape.setValidee(true);
        etape.setProgression(100);
        EtapeProgression enregistree = etapeRepository.save(etape);
        Stage stage = etape.getStage();
        notificationService.notifierUtilisateur(TypeNotification.ETAPE_VALIDEE,
                "Votre encadrant a validé l'étape « " + etape.getTitre() + " » du stage « "
                        + stage.getSujet() + " ».",
                stage.getEtudiant().getId(), stage.getId());
        journaliser(JournalActivite.ETAPE_VALIDEE, stage.getId(), "Étape « " + etape.getTitre() + " » validée (stage « "
                + stage.getSujet() + " »)");
        return DtoMapper.toDto(enregistree);
    }

    /**
     * L'encadrant renvoie une étape terminée en correction : l'étape repasse « en cours »,
     * son message est enregistré comme observation du stage et l'étudiant est notifié.
     */
    @Transactional
    public EtapeDto demanderCorrection(Long etapeId, CorrectionDto dto) {
        EtapeProgression etape = trouver(etapeId);
        if (etape.isValidee()) {
            throw new BusinessException("Cette étape est déjà validée : correction impossible");
        }
        if (etape.getStatut() != StatutEtape.TERMINEE) {
            throw new BusinessException("Seule une étape terminée peut être renvoyée en correction");
        }
        Stage stage = etape.getStage();
        Enseignant encadrant = stage.getEncadrant();
        if (encadrant == null) {
            throw new BusinessException("Ce stage n'a pas d'encadrant");
        }
        String commentaire = dto.commentaire().trim();

        etape.setStatut(StatutEtape.EN_COURS);
        EtapeProgression enregistree = etapeRepository.save(etape);

        Observation observation = new Observation();
        observation.setStage(stage);
        observation.setAuteur(encadrant);
        observation.setContenu("Étape « " + etape.getTitre() + " » à corriger.");
        observation.setRecommandation(commentaire);
        observationRepository.save(observation);

        notificationService.notifierUtilisateur(TypeNotification.CORRECTION_DEMANDEE,
                "Correction demandée sur l'étape « " + etape.getTitre() + " » : " + commentaire,
                stage.getEtudiant().getId(), stage.getId());
        journaliser(JournalActivite.CORRECTION_DEMANDEE, stage.getId(), "Correction demandée sur l'étape « "
                + etape.getTitre() + " » (stage « " + stage.getSujet() + " »)");
        return DtoMapper.toDto(enregistree);
    }

    @Transactional
    public void supprimer(Long etapeId) {
        etapeRepository.delete(trouver(etapeId));
    }

    private EtapeProgression trouver(Long id) {
        return etapeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Étape", id));
    }
}
