package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private static final String REDIRECT = "redirect:/notifications";

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public String liste(@AuthenticationPrincipal UtilisateurPrincipal u, Model model) {
        model.addAttribute("notifications", notificationService.lister(destinataire(u), role(u)));
        return "notifications";
    }

    @PostMapping("/{id}/lue")
    public String marquerLue(@PathVariable Long id,
                             @AuthenticationPrincipal UtilisateurPrincipal u,
                             RedirectAttributes ra) {
        // On ne marque que ses propres notifications.
        boolean aMoi = notificationService.lister(destinataire(u), role(u)).stream()
                .anyMatch(n -> n.id().equals(id));
        if (aMoi) {
            notificationService.marquerLue(id);
        } else {
            ra.addFlashAttribute("error", "Notification introuvable");
        }
        return REDIRECT;
    }

    @PostMapping("/lues")
    public String toutMarquerLu(@AuthenticationPrincipal UtilisateurPrincipal u) {
        notificationService.toutMarquerLu(destinataire(u), role(u));
        return REDIRECT;
    }

    // L'administrateur reçoit par rôle, les autres personnellement.
    private Long destinataire(UtilisateurPrincipal u) {
        return u.role() == Role.ADMIN ? null : u.id();
    }

    private Role role(UtilisateurPrincipal u) {
        return u.role() == Role.ADMIN ? Role.ADMIN : null;
    }
}