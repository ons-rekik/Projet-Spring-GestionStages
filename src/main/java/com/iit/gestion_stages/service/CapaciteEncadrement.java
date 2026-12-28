package com.iit.gestion_stages.service;

import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.StageRepository;

import java.util.List;

/** Capacité d'encadrement : un enseignant encadre au plus 10 stagiaires (valeur par défaut, réglable de 1 à 10). */
public final class CapaciteEncadrement {

    public static final int DEFAUT = 10;
    /** Un stage compte dans la charge tant qu'il est en cours ou prêt pour la soutenance. */
    public static final List<StatutStage> STATUTS_COMPTES = List.of(StatutStage.EN_COURS, StatutStage.TERMINE);

    private CapaciteEncadrement() {
    }

    public static int capaciteDe(Enseignant enseignant) {
        return enseignant.getCapaciteMax() == null ? DEFAUT : enseignant.getCapaciteMax();
    }

    public static long charge(StageRepository stageRepository, Long enseignantId) {
        return stageRepository.countByEncadrantIdAndStatutIn(enseignantId, STATUTS_COMPTES);
    }

    /** Refuse de confier un stage à un enseignant dont la capacité est atteinte (sauf s'il encadre déjà ce stage). */
    public static void verifier(StageRepository stageRepository, Enseignant enseignant, Stage stage) {
        if (stage.getEncadrant() != null && stage.getEncadrant().getId().equals(enseignant.getId())) {
            return;
        }
        int capacite = capaciteDe(enseignant);
        if (charge(stageRepository, enseignant.getId()) >= capacite) {
            throw new BusinessException(enseignant.getPrenom() + " " + enseignant.getNom()
                    + " a atteint sa capacité d'encadrement (" + capacite + " stagiaires)");
        }
    }
}
