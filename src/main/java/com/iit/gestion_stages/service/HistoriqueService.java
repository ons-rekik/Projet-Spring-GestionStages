package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.ActionJournalDto;
import com.iit.gestion_stages.dto.HistoriqueDto;
import com.iit.gestion_stages.dto.PageDto;
import com.iit.gestion_stages.entity.Historique;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.HistoriqueRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Consultation du journal d'activité (réservée à l'administration). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HistoriqueService {

    private final HistoriqueRepository historiqueRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final StageRepository stageRepository;

    public List<ActionJournalDto> actions() {
        return JournalActivite.LIBELLES.entrySet().stream()
                .map(e -> new ActionJournalDto(e.getKey(), e.getValue()))
                .toList();
    }

    public PageDto<HistoriqueDto> rechercher(String action, Long stageId, LocalDate du, LocalDate au,
                                             int page, int taille) {
        List<Historique> base = stageId != null
                ? historiqueRepository.findByStageIdOrderByDateDesc(stageId)
                : historiqueRepository.findAllByOrderByDateDesc();
        Map<String, String> noms = new HashMap<>();
        List<HistoriqueDto> filtres = base.stream()
                .filter(h -> action == null || action.isBlank() || action.equals(h.getAction()))
                .filter(h -> du == null || !h.getDate().toLocalDate().isBefore(du))
                .filter(h -> au == null || !h.getDate().toLocalDate().isAfter(au))
                .map(h -> versDto(h, noms))
                .toList();
        return PageDto.de(filtres, page, taille);
    }

    private HistoriqueDto versDto(Historique h, Map<String, String> noms) {
        // Le stage peut avoir été supprimé depuis : le journal garde alors l'action sans sujet.
        var stage = h.getStageId() == null ? null : stageRepository.findById(h.getStageId()).orElse(null);
        return new HistoriqueDto(h.getId(), h.getAction(),
                JournalActivite.LIBELLES.getOrDefault(h.getAction(), h.getAction()),
                h.getActeurId(), h.getActeurRole(), nomActeur(h, noms),
                h.getStageId(),
                stage == null ? null : stage.getSujet(),
                stage == null ? null : stage.getEtudiant().getPrenom() + " " + stage.getEtudiant().getNom(),
                h.getDescription(), h.getDate());
    }

    private String nomActeur(Historique h, Map<String, String> cache) {
        if (h.getActeurRole() == null) {
            return "Système";
        }
        if (h.getActeurRole() == Role.ADMIN) {
            return "Administration";
        }
        return cache.computeIfAbsent(h.getActeurRole() + ":" + h.getActeurId(), cle -> {
            String nom = h.getActeurRole() == Role.ENSEIGNANT
                    ? enseignantRepository.findById(h.getActeurId()).map(u -> u.getPrenom() + " " + u.getNom()).orElse(null)
                    : etudiantRepository.findById(h.getActeurId()).map(u -> u.getPrenom() + " " + u.getNom()).orElse(null);
            return nom == null ? "Compte supprimé" : nom;
        });
    }
}
