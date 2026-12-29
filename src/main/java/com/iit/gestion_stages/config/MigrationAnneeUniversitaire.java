package com.iit.gestion_stages.config;

import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.repository.StageRepository;
import com.iit.gestion_stages.service.AnneeUniversitaire;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Au démarrage, renseigne l'année universitaire des anciens stages qui ont une date de début. */
@Component
@RequiredArgsConstructor
public class MigrationAnneeUniversitaire implements ApplicationRunner {

    private final StageRepository stageRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (Stage stage : stageRepository.findAll()) {
            if (stage.getAnneeUniversitaire() == null && stage.getDateDebut() != null) {
                stage.setAnneeUniversitaire(AnneeUniversitaire.depuis(stage.getDateDebut()));
            }
        }
    }
}
