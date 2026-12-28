package com.iit.gestion_stages.dto;

import java.time.LocalDate;

/** Un livrable est soit un lien, soit un fichier (nomFichier, typeFichier et tailleFichier renseignés). */
public record LivrableDto(
        Long id,
        String titre,
        String lien,
        String nomFichier,
        String typeFichier,
        Long tailleFichier,
        LocalDate dateDepot,
        Long etapeId,
        String etapeTitre
) {}
