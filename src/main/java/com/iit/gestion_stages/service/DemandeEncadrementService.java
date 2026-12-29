package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.DemandeEncadrementDto;
import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.ProposerEncadrantsDto;
import com.iit.gestion_stages.dto.ReponseDemandeDto;
import com.iit.gestion_stages.entity.DemandeEncadrement;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.StatutDemande;
import com.iit.gestion_stages.entity.enums.StatutStage;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Workflow d'encadrement : l'admin propose au moins 2 enseignants, dans l'ordre.
 * Une seule demande est « en attente » à la fois ; un refus fait passer la suivante en attente ;
 * si tous refusent, l'administration est notifiée et propose d'autres enseignants (nouveau tour).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DemandeEncadrementService {

    private static final List<StatutDemande> ACTIVES = List.of(StatutDemande.EN_FILE, StatutDemande.EN_ATTENTE);

    private final DemandeEncadrementRepository demandeRepository;
    private final StageRepository stageRepository;
    private final EnseignantRepository enseignantRepository;
    private final NotificationService notificationService;

    /** Journal d'activité (facultatif : absent dans les tests qui construisent le service à la main). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private JournalActivite journal;

    private void journaliser(String action, Long stageId, String description) {
        JournalActivite.noter(journal, action, stageId, description);
    }

    public List<DemandeEncadrementDto> listerParStage(Long stageId) {
        trouverStage(stageId);
        return demandeRepository.findByStageIdOrderByTourAscOrdreAsc(stageId).stream()
                .map(DtoMapper::toDto).toList();
    }

    /** « Mes demandes » : les demandes qui attendent la réponse de cet enseignant. */
    public List<DemandeEncadrementDto> listerEnAttentePourEnseignant(Long enseignantId) {
        return demandeRepository
                .findByEnseignantIdAndStatutOrderByDateEnvoiDesc(enseignantId, StatutDemande.EN_ATTENTE).stream()
                .map(DtoMapper::toDto).toList();
    }

    @Transactional
    public List<DemandeEncadrementDto> proposer(Long stageId, ProposerEncadrantsDto dto) {
        Stage stage = trouverStage(stageId);
        if (stage.getEncadrant() != null) {
            throw new BusinessException("Ce stage a déjà un encadrant");
        }
        if (stage.getStatut() != StatutStage.EN_ATTENTE) {
            throw new BusinessException("Seul un stage en attente peut recevoir des demandes d'encadrement");
        }
        List<DemandeEncadrement> existantes = demandeRepository.findByStageIdOrderByTourAscOrdreAsc(stageId);
        if (existantes.stream().anyMatch(d -> ACTIVES.contains(d.getStatut()))) {
            throw new BusinessException("Une demande d'encadrement est déjà en cours pour ce stage");
        }
        List<Long> ids = dto.enseignantIds();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new BusinessException("Un même enseignant ne peut pas être choisi deux fois");
        }
        boolean inclureRefuses = Boolean.TRUE.equals(dto.inclureRefuses());
        Set<Long> dejaRefuses = existantes.stream()
                .filter(d -> d.getStatut() == StatutDemande.REFUSEE)
                .map(d -> d.getEnseignant().getId())
                .collect(Collectors.toSet());
        if (ids.size() < 2 && !inclureRefuses) {
            throw new BusinessException("Choisissez au moins 2 enseignants "
                    + "(1 seul suffit si vous reproposez un enseignant qui a déjà refusé)");
        }
        int tour = existantes.stream().mapToInt(DemandeEncadrement::getTour).max().orElse(0) + 1;

        List<DemandeEncadrement> demandes = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Long enseignantId = ids.get(i);
            Enseignant enseignant = enseignantRepository.findById(enseignantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Enseignant", enseignantId));
            if (!inclureRefuses && dejaRefuses.contains(enseignantId)) {
                throw new BusinessException(nomComplet(enseignant)
                        + " a déjà refusé d'encadrer ce stage : choisissez un autre enseignant");
            }
            DemandeEncadrement d = new DemandeEncadrement();
            d.setStage(stage);
            d.setEnseignant(enseignant);
            d.setOrdre(i + 1);
            d.setTour(tour);
            if (i == 0) {
                d.setStatut(StatutDemande.EN_ATTENTE);
                d.setDateEnvoi(LocalDateTime.now());
            } else {
                d.setStatut(StatutDemande.EN_FILE);
            }
            demandes.add(d);
        }
        List<DemandeEncadrement> enregistrees = demandeRepository.saveAll(demandes);
        journaliser(JournalActivite.ENCADRANTS_PROPOSES, stage.getId(), enregistrees.size()
                + " enseignant(s) sollicité(s) pour le stage « " + stage.getSujet() + " »");
        notifierDemande(enregistrees.get(0));
        return enregistrees.stream().map(DtoMapper::toDto).toList();
    }

    @Transactional
    public DemandeEncadrementDto accepter(Long demandeId, ReponseDemandeDto dto) {
        DemandeEncadrement demande = trouverDemande(demandeId);
        verifierRepondant(demande, dto.enseignantId());

        demande.setStatut(StatutDemande.ACCEPTEE);
        demande.setDateReponse(LocalDateTime.now());

        Stage stage = demande.getStage();
        CapaciteEncadrement.verifier(stageRepository, demande.getEnseignant(), stage);
        stage.setEncadrant(demande.getEnseignant());
        if (stage.getStatut() == StatutStage.EN_ATTENTE) {
            stage.setStatut(StatutStage.EN_COURS);
        }
        stageRepository.save(stage);
        journaliser(JournalActivite.ENCADREMENT_ACCEPTE, stage.getId(), nomComplet(demande.getEnseignant())
                + " accepte d'encadrer le stage « " + stage.getSujet() + " »");

        // Les autres enseignants du tour n'ont plus à répondre.
        for (DemandeEncadrement autre : demandeRepository.findByStageIdAndStatutIn(stage.getId(), ACTIVES)) {
            if (!autre.getId().equals(demande.getId())) {
                autre.setStatut(StatutDemande.ANNULEE);
                demandeRepository.save(autre);
            }
        }
        return DtoMapper.toDto(demandeRepository.save(demande));
    }

    @Transactional
    public DemandeEncadrementDto refuser(Long demandeId, ReponseDemandeDto dto) {
        DemandeEncadrement demande = trouverDemande(demandeId);
        verifierRepondant(demande, dto.enseignantId());

        demande.setStatut(StatutDemande.REFUSEE);
        demande.setDateReponse(LocalDateTime.now());
        String motif = dto.motif() == null ? null : dto.motif().trim();
        demande.setMotifRefus(motif == null || motif.isEmpty() ? null : motif);
        demandeRepository.save(demande);

        Stage stage = demande.getStage();
        journaliser(JournalActivite.ENCADREMENT_REFUSE, stage.getId(), nomComplet(demande.getEnseignant())
                + " refuse d'encadrer le stage « " + stage.getSujet() + " »");
        Optional<DemandeEncadrement> suivante = demandeRepository
                .findByStageIdOrderByTourAscOrdreAsc(stage.getId()).stream()
                .filter(d -> d.getTour() == demande.getTour() && d.getStatut() == StatutDemande.EN_FILE)
                .findFirst();

        if (suivante.isPresent()) {
            DemandeEncadrement prochaine = suivante.get();
            prochaine.setStatut(StatutDemande.EN_ATTENTE);
            prochaine.setDateEnvoi(LocalDateTime.now());
            demandeRepository.save(prochaine);
            notifierDemande(prochaine);
        } else {
            notificationService.notifierRole(TypeNotification.ENCADREMENT_REFUSE,
                    "Tous les enseignants sollicités ont refusé d'encadrer le stage « " + stage.getSujet()
                            + " » de " + nomComplet(stage.getEtudiant())
                            + ". Veuillez proposer d'autres enseignants.",
                    Role.ADMIN, stage.getId());
        }
        return DtoMapper.toDto(demande);
    }

    // ---------- Règles communes ----------

    private void verifierRepondant(DemandeEncadrement demande, Long enseignantId) {
        if (!demande.getEnseignant().getId().equals(enseignantId)) {
            throw new BusinessException("Cette demande ne vous est pas adressée");
        }
        if (demande.getStatut() != StatutDemande.EN_ATTENTE) {
            throw new BusinessException("Cette demande n'attend pas de réponse (statut : " + demande.getStatut() + ")");
        }
    }

    private void notifierDemande(DemandeEncadrement demande) {
        Stage stage = demande.getStage();
        notificationService.notifierUtilisateur(TypeNotification.DEMANDE_ENCADREMENT,
                "Demande d'encadrement : stage « " + stage.getSujet() + " » de "
                        + nomComplet(stage.getEtudiant()) + " (" + stage.getEntreprise().getNom()
                        + "). Merci d'accepter ou de refuser.",
                demande.getEnseignant().getId(), stage.getId());
    }

    private Stage trouverStage(Long id) {
        return stageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", id));
    }

    private DemandeEncadrement trouverDemande(Long id) {
        return demandeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande d'encadrement", id));
    }

    private String nomComplet(com.iit.gestion_stages.entity.Utilisateur u) {
        return u.getPrenom() + " " + u.getNom();
    }
}
