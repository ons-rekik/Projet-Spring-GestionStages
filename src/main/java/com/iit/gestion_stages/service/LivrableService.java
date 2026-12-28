package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.LivrableCreateDto;
import com.iit.gestion_stages.dto.LivrableDto;
import com.iit.gestion_stages.entity.EtapeProgression;
import com.iit.gestion_stages.entity.Livrable;
import com.iit.gestion_stages.entity.enums.StatutEtape;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.LivrableRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LivrableService {

    private static final int TITRE_MAX = 150;

    private final LivrableRepository livrableRepository;
    private final StageRepository stageRepository;
    private final StockageFichierService stockage;

    /** Fichier d'un livrable, prêt à être envoyé au navigateur. */
    public record FichierLivrable(Resource ressource, String nom, Long taille) {}

    public List<LivrableDto> listerParStage(Long stageId) {
        if (!stageRepository.existsById(stageId)) {
            throw new ResourceNotFoundException("Stage", stageId);
        }
        return livrableRepository.findByStageId(stageId).stream().map(DtoMapper::toDto).toList();
    }

    @Transactional
    public LivrableDto deposer(Long stageId, LivrableCreateDto dto) {
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
        Livrable livrable = new Livrable();
        livrable.setStage(stage);
        livrable.setTitre(dto.titre());
        livrable.setLien(dto.lien());
        return DtoMapper.toDto(livrableRepository.save(livrable));
    }

    /** Dépôt d'un fichier envoyé depuis l'ordinateur de l'étudiant (10 Mo maximum). */
    @Transactional
    public LivrableDto deposerFichier(Long stageId, String titre, MultipartFile fichier) {
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage", stageId));
        if (titre == null || titre.isBlank()) {
            throw new BusinessException("Le titre est obligatoire");
        }
        if (titre.strip().length() > TITRE_MAX) {
            throw new BusinessException("Le titre ne doit pas dépasser " + TITRE_MAX + " caractères");
        }
        StockageFichierService.FichierStocke stocke = stockage.enregistrer(stageId, fichier);
        try {
            Livrable livrable = new Livrable();
            livrable.setStage(stage);
            livrable.setTitre(titre.strip());
            livrable.setNomFichier(stocke.nom());
            livrable.setTypeFichier(stocke.type());
            livrable.setTailleFichier(stocke.taille());
            livrable.setCheminFichier(stocke.chemin());
            return DtoMapper.toDto(livrableRepository.save(livrable));
        } catch (RuntimeException e) {
            stockage.supprimer(stocke.chemin());
            throw e;
        }
    }

    public FichierLivrable telecharger(Long id) {
        Livrable livrable = livrableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Livrable", id));
        if (livrable.getCheminFichier() == null) {
            throw new BusinessException("Ce livrable est un lien : il n'a pas de fichier à télécharger");
        }
        return new FichierLivrable(stockage.charger(livrable.getCheminFichier()),
                livrable.getNomFichier(), livrable.getTailleFichier());
    }

    @Transactional
    public void supprimer(Long id) {
        Livrable livrable = livrableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Livrable", id));
        EtapeProgression etape = livrable.getEtape();
        if (etape != null && (etape.isValidee() || etape.getStatut() == StatutEtape.TERMINEE)) {
            throw new BusinessException("Ce livrable appartient à une étape terminée ou validée : il ne peut plus être "
                    + "supprimé (l'encadrant peut demander une correction)");
        }
        String chemin = livrable.getCheminFichier();
        livrableRepository.delete(livrable);
        if (chemin != null) {
            stockage.supprimer(chemin);
        }
    }
}