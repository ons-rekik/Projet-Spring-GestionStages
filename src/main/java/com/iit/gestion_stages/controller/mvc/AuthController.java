package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pages d'authentification des pages web (SSR).
 * Le traitement du formulaire (POST /login) et la déconnexion (POST /deconnexion)
 * sont gérés par Spring Security, voir WebSecurityConfig.
 */
@Controller
public class AuthController {

    @GetMapping("/login")
    public String connexion(@AuthenticationPrincipal UtilisateurPrincipal utilisateur) {
        if (utilisateur != null) {
            return "redirect:/"; // déjà connecté
        }
        return "login";
    }

    @GetMapping("/acces-refuse")
    public String accesRefuse(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "acces-refuse";
    }
}