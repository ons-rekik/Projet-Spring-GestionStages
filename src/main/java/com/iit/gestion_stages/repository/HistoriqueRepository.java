package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Historique;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HistoriqueRepository extends JpaRepository<Historique, Long> {
    List<Historique> findAllByOrderByDateDesc();
    List<Historique> findByStageIdOrderByDateDesc(Long stageId);
}