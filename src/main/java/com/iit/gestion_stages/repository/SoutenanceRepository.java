package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Soutenance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SoutenanceRepository extends JpaRepository<Soutenance, Long> {

    Optional<Soutenance> findByStageId(Long stageId);

    List<Soutenance> findByDateHeureBetween(LocalDateTime debut, LocalDateTime fin);

    /** Sert à refuser la suppression d'un enseignant membre d'un jury (président ou rapporteur). */
    boolean existsByPresidentIdOrRapporteurId(Long presidentId, Long rapporteurId);
}