package com.iit.gestion_stages.dto;

import com.iit.gestion_stages.entity.enums.Role;

/** Informations du compte connecté. Ne contient jamais le mot de passe. */
public record ProfilDto(
        Long id,
        String nom,
        String prenom,
        String email,
        Role role,
        String matricule,
        String filiere,
        String niveau,
        String specialite,
        String departement,
        String encadrant,
        String entreprise
) {}
