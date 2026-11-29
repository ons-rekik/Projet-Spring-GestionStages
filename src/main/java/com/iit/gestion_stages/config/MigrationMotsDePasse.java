package com.iit.gestion_stages.config;

import com.iit.gestion_stages.entity.Utilisateur;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class MigrationMotsDePasse implements ApplicationRunner {

    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        etudiantRepository.findAll().forEach(this::migrer);
        enseignantRepository.findAll().forEach(this::migrer);
    }

    private void migrer(Utilisateur utilisateur) {
        String motDePasse = utilisateur.getMotDePasse();
        if (motDePasse != null && !motDePasse.isBlank() && !motDePasse.startsWith("$2")) {
            utilisateur.setMotDePasse(passwordEncoder.encode(motDePasse));
        }
    }
}