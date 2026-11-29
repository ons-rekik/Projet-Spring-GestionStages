package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.ConnexionReponseDto;
import com.iit.gestion_stages.dto.UtilisateurConnecteDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final long dureeMinutes;

    public JwtService(JwtEncoder encoder,
                      @Value("${app.jwt.expiration-minutes}") long dureeMinutes) {
        this.encoder = encoder;
        this.dureeMinutes = dureeMinutes;
    }

    public ConnexionReponseDto generer(UtilisateurConnecteDto utilisateur) {
        Instant maintenant = Instant.now();
        Instant expiration = maintenant.plus(dureeMinutes, ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("iit-gestion-stages")
                .issuedAt(maintenant)
                .expiresAt(expiration)
                .subject(String.valueOf(utilisateur.id()))
                .claim("email", utilisateur.email())
                .claim("nom", utilisateur.nom())
                .claim("prenom", utilisateur.prenom())
                .claim("role", utilisateur.role().name())
                .build();

        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        String jeton = encoder.encode(JwtEncoderParameters.from(entete, claims)).getTokenValue();
        return new ConnexionReponseDto(jeton, "Bearer", expiration, utilisateur);
    }
}