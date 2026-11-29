package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.dto.UtilisateurConnecteDto;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Met l'utilisateur connecté à disposition de toutes les vues (barre de navigation).
 */
@ControllerAdvice(basePackages = "com.iit.gestion_stages.controller.mvc")
public class UtilisateurConnecteAdvice {

    @ModelAttribute("utilisateurConnecte")
    public UtilisateurConnecteDto utilisateurConnecte(@AuthenticationPrincipal UtilisateurPrincipal utilisateur) {
        return utilisateur != null ? utilisateur.versDto() : null;
    }
}