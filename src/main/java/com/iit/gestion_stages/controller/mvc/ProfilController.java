package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.controller.mvc.form.MotDePasseForm;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.service.ProfilService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Page « Mon profil » : informations du compte et changement de mot de passe. */
@Controller
@RequestMapping("/profil")
public class ProfilController {

    private static final String VUE = "profil";

    private final ProfilService profilService;

    public ProfilController(ProfilService profilService) {
        this.profilService = profilService;
    }

    @GetMapping
    public String afficher(@AuthenticationPrincipal UtilisateurPrincipal utilisateur, Model model) {
        model.addAttribute("motDePasse", new MotDePasseForm());
        return charger(utilisateur, model);
    }

    @PostMapping
    public String changer(@Valid @ModelAttribute("motDePasse") MotDePasseForm form,
                          BindingResult result,
                          @AuthenticationPrincipal UtilisateurPrincipal utilisateur,
                          Model model, RedirectAttributes ra) {
        if (!result.hasFieldErrors("confirmation")
                && !Objects.equals(form.getNouveau(), form.getConfirmation())) {
            result.rejectValue("confirmation", "different", "La confirmation ne correspond pas");
        }
        // Le chiffrement BCrypt accepte 72 octets au maximum (un accent compte pour 2).
        if (!result.hasFieldErrors("nouveau")
                && form.getNouveau().getBytes(StandardCharsets.UTF_8).length > 72) {
            result.rejectValue("nouveau", "long", "Mot de passe trop long");
        }
        if (result.hasErrors()) {
            return charger(utilisateur, model);
        }

        try {
            profilService.changerMotDePasse(utilisateur.id(), utilisateur.role(),
                    form.getAncien(), form.getNouveau());
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return charger(utilisateur, model);
        }
        ra.addFlashAttribute("success", "Mot de passe modifié avec succès");
        return "redirect:/profil";
    }

    private String charger(UtilisateurPrincipal utilisateur, Model model) {
        // « compte » et non « profil » : ce nom est déjà utilisé par LayoutAdvice.
        model.addAttribute("compte", profilService.profil(utilisateur.id(), utilisateur.role()));
        return VUE;
    }
}