package com.iit.gestion_stages.service;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.entity.Utilisateur;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class UtilisateurDetailsService implements UserDetailsService {

    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final String adminEmail;
    private final String adminHash;

    public UtilisateurDetailsService(EtudiantRepository etudiantRepository,
                                     EnseignantRepository enseignantRepository,
                                     PasswordEncoder passwordEncoder,
                                     @Value("${app.admin.email}") String adminEmail,
                                     @Value("${app.admin.password}") String adminMotDePasse) {
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.adminEmail = adminEmail;
        this.adminHash = passwordEncoder.encode(adminMotDePasse);
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String identifiant = email.trim();

        if (identifiant.equalsIgnoreCase(adminEmail)) {
            return new UtilisateurPrincipal(0L, "Administrateur", "IIT", adminEmail, adminHash, Role.ADMIN);
        }

        Utilisateur utilisateur = chercher(identifiant)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));
        String motDePasse = utilisateur.getMotDePasse();
        if (motDePasse == null || motDePasse.isBlank()) {
            throw new UsernameNotFoundException("Compte sans mot de passe");
        }
        return new UtilisateurPrincipal(utilisateur.getId(), utilisateur.getNom(), utilisateur.getPrenom(),
                utilisateur.getEmail(), motDePasse, utilisateur.getRole());
    }

    private Optional<Utilisateur> chercher(String email) {
        Optional<Utilisateur> etudiant = etudiantRepository.findByEmail(email).map(e -> (Utilisateur) e);
        if (etudiant.isPresent()) {
            return etudiant;
        }
        return enseignantRepository.findByEmail(email).map(e -> (Utilisateur) e);
    }
}