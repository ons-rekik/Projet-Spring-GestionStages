package com.iit.gestion_stages.dto;

import java.util.List;

/** Compte rendu d'un import : les lignes valides sont créées, les autres sont listées avec leur motif. */
public record ImportResultatDto(
        int lignesLues,
        int crees,
        List<Compte> comptes,
        List<Erreur> erreurs
) {
    /** Le mot de passe temporaire n'est montré qu'une seule fois, à l'administration. */
    public record Compte(String prenom, String nom, String email, String motDePasseTemporaire) {}

    public record Erreur(int ligne, String message) {}
}
