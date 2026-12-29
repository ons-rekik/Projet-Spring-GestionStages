package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.NotificationDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.AccesService;
import com.iit.gestion_stages.service.AccesService.CibleNotifications;
import com.iit.gestion_stages.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Notifications de la personne connectée. Les paramètres « destinataireId » et « role » ne sont
 * respectés que pour l'administration : tout autre utilisateur ne lit que ses propres notifications.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationRestController {

    private final AccesService acces;
    private final NotificationService notificationService;

    @GetMapping
    public List<NotificationDto> lister(@RequestParam(required = false) Long destinataireId,
                                        @RequestParam(required = false) Role role,
                                        Authentication auth) {
        CibleNotifications cible = acces.cibleNotifications(auth, destinataireId, role);
        return notificationService.lister(cible.destinataireId(), cible.role());
    }

    @GetMapping("/non-lues")
    public Map<String, Long> compterNonLues(@RequestParam(required = false) Long destinataireId,
                                            @RequestParam(required = false) Role role,
                                            Authentication auth) {
        CibleNotifications cible = acces.cibleNotifications(auth, destinataireId, role);
        return Map.of("nombre", notificationService.compterNonLues(cible.destinataireId(), cible.role()));
    }

    @PutMapping("/{id}/lue")
    public NotificationDto marquerLue(@PathVariable Long id, Authentication auth) {
        acces.verifierNotification(id, auth);
        return notificationService.marquerLue(id);
    }

    @PutMapping("/lues")
    public Map<String, Integer> toutMarquerLu(@RequestParam(required = false) Long destinataireId,
                                              @RequestParam(required = false) Role role,
                                              Authentication auth) {
        CibleNotifications cible = acces.cibleNotifications(auth, destinataireId, role);
        return Map.of("marquees", notificationService.toutMarquerLu(cible.destinataireId(), cible.role()));
    }
}
