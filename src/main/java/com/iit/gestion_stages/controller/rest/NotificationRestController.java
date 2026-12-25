package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.NotificationDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Notifications : on filtre soit par personne (?destinataireId=3), soit par rôle (?role=ADMIN,
 * le compte administrateur n'étant pas en base).
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationRestController {

    private final NotificationService notificationService;

    @GetMapping
    public List<NotificationDto> lister(@RequestParam(required = false) Long destinataireId,
                                        @RequestParam(required = false) Role role) {
        return notificationService.lister(destinataireId, role);
    }

    @GetMapping("/non-lues")
    public Map<String, Long> compterNonLues(@RequestParam(required = false) Long destinataireId,
                                            @RequestParam(required = false) Role role) {
        return Map.of("nombre", notificationService.compterNonLues(destinataireId, role));
    }

    @PutMapping("/{id}/lue")
    public NotificationDto marquerLue(@PathVariable Long id) {
        return notificationService.marquerLue(id);
    }

    @PutMapping("/lues")
    public Map<String, Integer> toutMarquerLu(@RequestParam(required = false) Long destinataireId,
                                              @RequestParam(required = false) Role role) {
        return Map.of("marquees", notificationService.toutMarquerLu(destinataireId, role));
    }
}
