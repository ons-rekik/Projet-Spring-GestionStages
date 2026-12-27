package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    Optional<Evaluation> findByStageId(Long stageId);
}