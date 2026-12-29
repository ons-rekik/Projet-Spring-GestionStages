package com.iit.gestion_stages.dto;

import java.util.List;

/** Valeurs réellement présentes, pour remplir les listes déroulantes de filtres. */
public record FiltresEtudiantsDto(List<String> filieres, List<String> niveaux) {}
