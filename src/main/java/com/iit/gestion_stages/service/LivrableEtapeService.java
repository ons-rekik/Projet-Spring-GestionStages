package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.AvancementDto;
import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.LivrableCreateDto;
import com.iit.gestion_stages.dto.LivrableDto;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Livrable;
import com.iit.gestion_stages.entity.enums.StatutEtape;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.EtapeProgressionRepository;
import com.iit.gestion_stages.repository.LivrableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LivrableEtapeService {

    private final LivrableRepository livrableRepository;
    private final EtapeProgressionRepository etapeRepository;
    private final LivrableService livrableService;
    private final EtapeService etapeService;

    /** L'étudiant termine une tâche en joignant son livrable. */
    @Transactional
    public void terminer(Long stageId, Long etapeId, String titre, String lien, MultipartFile fichier) {
        String titreNet = (titre == null || titre.isBlank()) ? "Livrable" : titre.strip();
        String lienNet = (lien == null || lien.isBlank()) ? null : lien.strip();
        if (titreNet.length() > 150) {
            throw new BusinessException("Le titre ne doit pas dépasser 150 caractères");
        }
        if (lienNet != null && (lienNet.length() > 255 || !lienNet.matches("https?://\\S+"))) {
            throw new BusinessException("Le lien doit commencer par http:// ou https://");
        }
        deposer(stageId, etapeId, new LivrableCreateDto(titreNet, lienNet), fichier);
        etapeService.declarerAvancement(etapeId, new AvancementDto(StatutEtape.TERMINEE));
    }

    @Transactional
    public void deposer(Long stageId, Long etapeId, LivrableCreateDto dto, MultipartFile fichier) {
        boolean avecFichier = fichier != null && !fichier.isEmpty();
        boolean avecLien = dto.lien() != null;
        if (avecFichier == avecLien) {
            throw new BusinessException("Joignez soit un lien, soit un fichier");
        }

        EtapeProgression etape = null;
        if (etapeId != null) {
            etape = etapeRepository.findById(etapeId)
                    .filter(e -> e.getStage().getId().equals(stageId))
                    .orElseThrow(() -> new ResourceNotFoundException("Étape", etapeId));
            if (etape.isValidee()) {
                throw new BusinessException("Cette étape est déjà validée");
            }
        }

        LivrableDto cree = avecFichier
                ? livrableService.deposerFichier(stageId, dto.titre(), fichier)
                : livrableService.deposer(stageId, dto);

        if (etape != null) {
            Livrable livrable = livrableRepository.findById(cree.id())
                    .orElseThrow(() -> new ResourceNotFoundException("Livrable", cree.id()));
            livrable.setEtape(etape);
        }
    }

    /** Livrables d'une tâche, les plus récents d'abord. */
    public List<LivrableDto> listerParEtape(Long etapeId) {
        return livrableRepository.findByEtapeId(etapeId).stream()
                .map(DtoMapper::toDto)
                .sorted(Comparator.comparing(LivrableDto::id).reversed())
                .toList();
    }

    public Map<Long, String> titresDesEtapes(Long stageId) {
        Map<Long, String> titres = new HashMap<>();
        for (Livrable l : livrableRepository.findByStageId(stageId)) {
            if (l.getEtape() != null) {
                titres.put(l.getId(), l.getEtape().getTitre());
            }
        }
        return titres;
    }
}