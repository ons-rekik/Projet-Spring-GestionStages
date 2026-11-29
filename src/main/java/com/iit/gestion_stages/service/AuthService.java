package com.iit.gestion_stages.service;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.ConnexionDto;
import com.iit.gestion_stages.dto.ConnexionReponseDto;
import com.iit.gestion_stages.exception.AuthentificationException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TentativesConnexionService tentatives;
    private final JwtService jwtService;

    public ConnexionReponseDto connecter(ConnexionDto dto) {
        String email = dto.email().trim();
        tentatives.verifier(email);
        try {
            Authentication authentification = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, dto.motDePasse()));
            UtilisateurPrincipal utilisateur = (UtilisateurPrincipal) authentification.getPrincipal();
            tentatives.enregistrerSucces(email);
            return jwtService.generer(utilisateur.versDto());
        } catch (AuthenticationException e) {
            tentatives.enregistrerEchec(email);
            throw new AuthentificationException("Email ou mot de passe incorrect");
        }
    }
}