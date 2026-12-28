package com.iit.gestion_stages.controller.mvc;

import com.iit.gestion_stages.config.UtilisateurPrincipal;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Nombre de notifications non lues, affiché sur la cloche de toutes les pages. */
@ControllerAdvice(basePackages = "com.iit.gestion_stages.controller.mvc")
public class NotificationAdvice {

    private final NotificationService notificationService;

    public NotificationAdvice(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute("nbNonLues")
    public long nbNonLues(@AuthenticationPrincipal UtilisateurPrincipal u) {
        if (u == null) {
            return 0;
        }
        return u.role() == Role.ADMIN
                ? notificationService.compterNonLues(null, Role.ADMIN)
                : notificationService.compterNonLues(u.id(), null);
    }
}