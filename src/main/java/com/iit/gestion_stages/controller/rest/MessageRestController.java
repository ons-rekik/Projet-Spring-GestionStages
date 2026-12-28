package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.MessageCreateDto;
import com.iit.gestion_stages.dto.MessageDto;
import com.iit.gestion_stages.dto.MessagesNonLusDto;
import com.iit.gestion_stages.service.AccesService;
import com.iit.gestion_stages.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Messagerie étudiant / encadrant. L'envoi est réservé à ces deux rôles (SecurityConfig) ; l'administration peut lire. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MessageRestController {

    private final AccesService acces;
    private final MessageService messageService;

    @GetMapping("/stages/{stageId}/messages")
    public List<MessageDto> lister(@PathVariable Long stageId, Authentication auth) {
        acces.verifierStage(stageId, auth);
        return messageService.lister(stageId);
    }

    @PostMapping("/stages/{stageId}/messages")
    public ResponseEntity<MessageDto> envoyer(@PathVariable Long stageId, @Valid @RequestBody MessageCreateDto dto,
                                              Authentication auth) {
        acces.verifierStage(stageId, auth);
        AccesService.Acteur acteur = acces.acteur(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(messageService.envoyer(stageId, acteur.id(), acteur.role(), dto.contenu()));
    }

    @PutMapping("/stages/{stageId}/messages/lus")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marquerLus(@PathVariable Long stageId, Authentication auth) {
        acces.verifierStage(stageId, auth);
        messageService.marquerLus(stageId, acces.acteur(auth).role());
    }

    @GetMapping("/messages/non-lus")
    public MessagesNonLusDto nonLus(Authentication auth) {
        AccesService.Acteur acteur = acces.acteur(auth);
        return messageService.nonLus(acteur.id(), acteur.role());
    }
}
