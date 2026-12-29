package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DemandeEncadrementRepository extends JpaRepository<DemandeEncadrement, Long> {

    List<DemandeEncadrement> findByStageIdOrderByTourAscOrdreAsc(Long stageId);

    List<DemandeEncadrement> findByEnseignantIdAndStatutOrderByDateEnvoiDesc(Long enseignantId, StatutDemande statut);

    List<DemandeEncadrement> findByStageIdAndStatutIn(Long stageId, Collection<StatutDemande> statuts);

    /** Sert à refuser la suppression d'un enseignant qui a des demandes. */
    boolean existsByEnseignantId(Long enseignantId);
}