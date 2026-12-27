package com.iit.gestion_stages.controller.mvc.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MotDePasseForm {

    @NotBlank(message = "Le mot de passe actuel est obligatoire")
    private String ancien;

    @NotBlank(message = "Le nouveau mot de passe est obligatoire")
    @Size(min = 8, max = 72, message = "Entre 8 et 72 caractères")
    private String nouveau;

    @NotBlank(message = "Confirmez le nouveau mot de passe")
    private String confirmation;
}