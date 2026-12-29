package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record EnseignantCreateDto(
        @NotBlank(message = "Le nom est obligatoire") String nom,
        @NotBlank(message = "Le prénom est obligatoire") String prenom,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") String email,
        String motDePasse,
        String specialite,
        String departement,
        @Min(value = 1, message = "La capacité d'encadrement doit être comprise entre 1 et 10")
        @Max(value = 10, message = "La capacité d'encadrement doit être comprise entre 1 et 10")
        Integer capaciteMax
) {
    /** Sans capacité : valeur par défaut (10). Conservé pour les formulaires qui n'ont pas ce champ. */
    public EnseignantCreateDto(String nom, String prenom, String email, String motDePasse,
                               String specialite, String departement) {
        this(nom, prenom, email, motDePasse, specialite, departement, null);
    }
}