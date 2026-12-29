package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.StatistiquesDetailDto;
import com.iit.gestion_stages.dto.StatistiquesDetailDto.ChargeEncadrant;
import com.iit.gestion_stages.dto.StatistiquesDetailDto.Repartition;
import com.iit.gestion_stages.dto.StatistiquesDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Soutenance;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EntrepriseRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatistiquesService {

    private static final int TOP_ENTREPRISES = 5;

    private final StageRepository stageRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final SoutenanceRepository soutenanceRepository;

    public StatistiquesDto obtenir() {
        Map<StatutStage, Long> parStatut = new EnumMap<>(StatutStage.class);
        for (StatutStage statut : StatutStage.values()) {
            parStatut.put(statut, stageRepository.countByStatut(statut));
        }
        return new StatistiquesDto(
                stageRepository.count(),
                parStatut,
                stageRepository.findByEncadrantIsNull().size(),
                etudiantRepository.count(),
                enseignantRepository.count(),
                entrepriseRepository.count());
    }

    public StatistiquesDetailDto detail() {
        return detail(LocalDateTime.now());
    }

    public StatistiquesDetailDto detail(LocalDateTime maintenant) {
        List<Stage> stages = stageRepository.findAll();
        List<Soutenance> soutenances = soutenanceRepository.findAll();

        List<Repartition> parEntreprise = compter(stages, s -> s.getEntreprise().getNom()).stream()
                .limit(TOP_ENTREPRISES).toList();
        List<Repartition> parFiliere = compter(stages, s -> {
            String filiere = s.getEtudiant().getFiliere();
            return filiere == null || filiere.isBlank() ? "Non renseignée" : filiere;
        });

        Map<String, Long> mois = stages.stream()
                .filter(s -> s.getDateDebut() != null)
                .collect(Collectors.groupingBy(s -> s.getDateDebut().toString().substring(0, 7),
                        TreeMap::new, Collectors.counting()));
        List<Repartition> parMois = mois.entrySet().stream()
                .map(e -> new Repartition(e.getKey(), e.getValue())).toList();

        List<ChargeEncadrant> charge = enseignantRepository.findAll().stream()
                .map(e -> chargeDe(e, stages))
                .sorted(Comparator.comparingLong(ChargeEncadrant::actifs).reversed()
                        .thenComparing(ChargeEncadrant::nom))
                .toList();

        long aVenir = soutenances.stream()
                .filter(s -> s.getDateHeure() != null && !s.getDateHeure().isBefore(maintenant)).count();
        long passees = soutenances.stream()
                .filter(s -> s.getDateHeure() != null && s.getDateHeure().isBefore(maintenant)).count();
        long pretsSansDate = stages.stream()
                .filter(s -> s.getStatut() == StatutStage.TERMINE && s.getSoutenance() == null).count();

        long dureeMoyenne = Math.round(stages.stream()
                .filter(s -> s.getDateDebut() != null && s.getDateFin() != null)
                .mapToLong(s -> ChronoUnit.DAYS.between(s.getDateDebut(), s.getDateFin()))
                .average().orElse(0));

        return new StatistiquesDetailDto(parEntreprise, parFiliere, parMois, charge,
                aVenir, passees, pretsSansDate, dureeMoyenne);
    }

    private ChargeEncadrant chargeDe(Enseignant enseignant, List<Stage> stages) {
        List<Stage> siens = stages.stream()
                .filter(s -> s.getEncadrant() != null && s.getEncadrant().getId().equals(enseignant.getId()))
                .toList();
        long actifs = siens.stream()
                .filter(s -> s.getStatut() == StatutStage.EN_COURS || s.getStatut() == StatutStage.TERMINE).count();
        return new ChargeEncadrant(enseignant.getPrenom() + " " + enseignant.getNom(), actifs, siens.size());
    }

    private List<Repartition> compter(List<Stage> stages, Function<Stage, String> cle) {
        return stages.stream().collect(Collectors.groupingBy(cle, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new Repartition(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(Repartition::valeur).reversed().thenComparing(Repartition::libelle))
                .toList();
    }
}