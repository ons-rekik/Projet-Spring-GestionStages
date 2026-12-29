package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.ChargeEncadrantDto;
import com.iit.gestion_stages.dto.DtoMapper;
import com.iit.gestion_stages.dto.EnseignantCreateDto;
import com.iit.gestion_stages.dto.EnseignantDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.DemandeEncadrementRepository;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.SoutenanceRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.StageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnseignantService {

    private final EnseignantRepository enseignantRepository;
    private final EtudiantRepository etudiantRepository;
    private final StageRepository stageRepository;
    private final DemandeEncadrementRepository demandeRepository;
    private final SoutenanceRepository soutenanceRepository;
    private final PasswordEncoder passwordEncoder;

    public List<EnseignantDto> lister() {
        return enseignantRepository.findAll().stream().map(DtoMapper::toDto).toList();
    }

    public List<ChargeEncadrantDto> charges() {
        return enseignantRepository.findAll().stream()
                .map(e -> new ChargeEncadrantDto(e.getId(), e.getNom(), e.getPrenom(),
                        CapaciteEncadrement.charge(stageRepository, e.getId()), CapaciteEncadrement.capaciteDe(e)))
                .toList();
    }

    public EnseignantDto obtenir(Long id) {
        return DtoMapper.toDto(trouver(id));
    }

    @Transactional
    public EnseignantDto creer(EnseignantCreateDto dto) {
        verifierEmailDisponible(dto.email(), null);
        Enseignant enseignant = new Enseignant();
        appliquer(dto, enseignant);
        return DtoMapper.toDto(enseignantRepository.save(enseignant));
    }

    @Transactional
    public EnseignantDto modifier(Long id, EnseignantCreateDto dto) {
        Enseignant enseignant = trouver(id);
        verifierEmailDisponible(dto.email(), id);
        appliquer(dto, enseignant);
        return DtoMapper.toDto(enseignantRepository.save(enseignant));
    }

    @Transactional
    public void supprimer(Long id) {
        Enseignant enseignant = trouver(id);
        if (!stageRepository.findByEncadrantId(id).isEmpty()) {
            throw new BusinessException("Impossible de supprimer cet enseignant : il encadre un ou plusieurs stages");
        }
        if (demandeRepository.existsByEnseignantId(id)) {
            throw new BusinessException("Impossible de supprimer cet enseignant : il a des demandes d'encadrement");
        }
        if (soutenanceRepository.existsByPresidentIdOrRapporteurId(id, id)) {
            throw new BusinessException("Impossible de supprimer cet enseignant : il est membre d'un jury de soutenance");
        }
        enseignantRepository.delete(enseignant);
    }

    private Enseignant trouver(Long id) {
        return enseignantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enseignant", id));
    }

    private void verifierEmailDisponible(String email, Long idCourant) {
        boolean pris = enseignantRepository.findByEmail(email)
                .filter(e -> !e.getId().equals(idCourant))
                .isPresent()
                || etudiantRepository.findByEmail(email).isPresent();
        if (pris) {
            throw new BusinessException("Cet email est déjà utilisé : " + email);
        }
    }

    private void appliquer(EnseignantCreateDto dto, Enseignant enseignant) {
        enseignant.setNom(dto.nom());
        enseignant.setPrenom(dto.prenom());
        enseignant.setEmail(dto.email());
        if (dto.motDePasse() != null && !dto.motDePasse().isBlank()) {
            enseignant.setMotDePasse(passwordEncoder.encode(dto.motDePasse()));
        }
        enseignant.setSpecialite(dto.specialite());
        enseignant.setDepartement(dto.departement());
        enseignant.setCapaciteMax(dto.capaciteMax());
    }
}