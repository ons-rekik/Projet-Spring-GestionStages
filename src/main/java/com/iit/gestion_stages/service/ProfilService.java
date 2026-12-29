package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.ProfilDto;
import com.iit.gestion_stages.entity.Enseignant;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.entity.Stage;
import com.iit.gestion_stages.entity.Utilisateur;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import com.iit.gestion_stages.repository.StageRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Profil de l'utilisateur connecté et changement de son mot de passe. */
@Service
public class ProfilService {

    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final StageRepository stageRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;

    public ProfilService(EtudiantRepository etudiantRepository,
                         EnseignantRepository enseignantRepository,
                         StageRepository stageRepository,
                         PasswordEncoder passwordEncoder,
                         @Value("${app.admin.email}") String adminEmail) {
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.stageRepository = stageRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
    }

    @Transactional(readOnly = true)
    public ProfilDto profil(Long utilisateurId, Role role) {
        if (role == Role.ADMIN) {
            return new ProfilDto(0L, "Administrateur", "IIT", adminEmail, Role.ADMIN,
                    null, null, null, null, null, null, null);
        }
        if (role == Role.ETUDIANT) {
            Etudiant e = etudiant(utilisateurId);
            List<Stage> stages = stageRepository.findByEtudiantId(e.getId());
            Stage stage = stages.isEmpty() ? null : stages.get(stages.size() - 1);
            String encadrant = stage == null || stage.getEncadrant() == null ? null
                    : stage.getEncadrant().getPrenom() + " " + stage.getEncadrant().getNom();
            String entreprise = stage == null ? null : stage.getEntreprise().getNom();
            return new ProfilDto(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(), e.getRole(),
                    e.getMatricule(), e.getFiliere(), e.getNiveau(), null, null, encadrant, entreprise);
        }
        Enseignant e = enseignant(utilisateurId);
        return new ProfilDto(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(), e.getRole(),
                null, null, null, e.getSpecialite(), e.getDepartement(), null, null);
    }

    @Transactional
    public void changerMotDePasse(Long utilisateurId, Role role, String ancien, String nouveau) {
        if (role == Role.ADMIN) {
            throw new BusinessException("Le mot de passe de l'administrateur est défini dans la configuration du serveur");
        }
        Utilisateur utilisateur = role == Role.ETUDIANT ? etudiant(utilisateurId) : enseignant(utilisateurId);
        if (!passwordEncoder.matches(ancien, utilisateur.getMotDePasse())) {
            throw new BusinessException("Le mot de passe actuel est incorrect");
        }
        if (nouveau.equals(ancien)) {
            throw new BusinessException("Le nouveau mot de passe doit être différent de l'actuel");
        }
        utilisateur.setMotDePasse(passwordEncoder.encode(nouveau));
    }

    private Etudiant etudiant(Long id) {
        return etudiantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Étudiant introuvable : " + id));
    }

    private Enseignant enseignant(Long id) {
        return enseignantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enseignant introuvable : " + id));
    }
}
