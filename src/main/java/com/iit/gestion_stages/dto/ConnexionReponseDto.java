package com.iit.gestion_stages.dto;

import java.time.Instant;

public record ConnexionReponseDto(
        String token,
        String type,
        Instant expireLe,
        UtilisateurConnecteDto utilisateur
) {}