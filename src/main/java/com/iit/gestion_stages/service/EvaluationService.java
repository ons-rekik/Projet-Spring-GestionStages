package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.EvaluationCreateDto;
import com.iit.gestion_stages.dto.EvaluationDto;
import com.iit.gestion_stages.entity.Evaluation;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.EvaluationRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

/**
 * Évaluation finale d'un stage par l'administration, une fois la soutenance passée :
 * enregistrer la note valide le stage et prévient l'étudiant.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EvaluationService {

    private final EvaluationRepository evaluationRepository;
    private final StageRepository stageRepository;
    private final NotificationService notificationService;

    /** Journal d'activité (facultatif : absent dans les tests qui construisent le service à la main). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private JournalActivite journal;

    public EvaluationDto obtenir(Long stageId) {
        return evaluationRepository.findByStageId(stageId).map(DtoMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Évaluation du stage", stageId));
    }

    /** Crée l'évaluation d'un stage soutenu (le stage devient « validé »), ou corrige celle d'un stage validé. */
    @Transactional
    public EvaluationDto enregistrer(Long stageId, EvaluationCreateDto dto) {
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
        double note = Math.round(dto.note() * 100.0) / 100.0;
        String appreciation = dto.appreciation() == null || dto.appreciation().isBlank() ? null : dto.appreciation().trim();
        Optional<Evaluation> existante = evaluationRepository.findByStageId(stageId);

        if (existante.isPresent()) {
            Evaluation evaluation = existante.get();
            evaluation.setNote(note);
            evaluation.setAppreciation(appreciation);
            Evaluation enregistree = evaluationRepository.save(evaluation);
            JournalActivite.noter(journal, JournalActivite.EVALUATION_MODIFIEE, stageId,
                    "Évaluation du stage « " + stage.getSujet() + " » modifiée : " + formater(note) + "/20");
            return DtoMapper.toDto(enregistree);
        }

        if (stage.getStatut() != StatutStage.SOUTENU) {
            throw new BusinessException("Seul un stage soutenu peut être évalué (statut actuel : " + stage.getStatut() + ")");
        }
        Evaluation evaluation = new Evaluation();
        evaluation.setStage(stage);
        evaluation.setNote(note);
        evaluation.setAppreciation(appreciation);
        Evaluation enregistree = evaluationRepository.save(evaluation);
        stage.setStatut(StatutStage.VALIDE);
        stageRepository.save(stage);

        notificationService.notifierUtilisateur(TypeNotification.STAGE_VALIDE,
                "Votre stage « " + stage.getSujet() + " » est validé. Note : " + formater(note) + "/20.",
                stage.getEtudiant().getId(), stageId);
        JournalActivite.noter(journal, JournalActivite.STAGE_VALIDE, stageId,
                "Stage « " + stage.getSujet() + " » validé, note " + formater(note) + "/20");
        return DtoMapper.toDto(enregistree);
    }

    private static String formater(double note) {
        return note == Math.rint(note) ? String.valueOf((long) note) : String.format(Locale.FRANCE, "%.2f", note);
    }
}
