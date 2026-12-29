package com.iit.gestion_stages.controller.mvc.form;

import com.iit.gestion_stages.dto.LivrableCreateDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Objet de formulaire SSR pour le dépôt d'un livrable (titre + lien facultatif).
 * Le lien est limité aux adresses http(s) : un lien « javascript:... » serait
 * dangereux une fois affiché comme lien cliquable.
 */
@Getter
@Setter
@NoArgsConstructor
public class LivrableForm {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255, message = "Le titre ne doit pas dépasser 255 caractères")
    private String titre;

    @Size(max = 255, message = "Le lien ne doit pas dépasser 255 caractères")
    @Pattern(regexp = "^(https?://\\S+)?$",
            message = "Le lien doit commencer par http:// ou https:// et ne pas contenir d'espace")
    private String lien;

    /** Formulaire -> DTO attendu par LivrableService.deposer(). */
    public LivrableCreateDto toCreateDto() {
        String lienNettoye = (lien == null || lien.isBlank()) ? null : lien.trim();
        return new LivrableCreateDto(titre.trim(), lienNettoye);
    }
}