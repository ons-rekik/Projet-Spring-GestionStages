package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.MotDePasseDto;
import com.iit.gestion_stages.dto.ProfilDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.ProfilService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Le profil est toujours celui de la personne connectée : l'identité vient du jeton, jamais de l'URL. */
@RestController
@RequestMapping("/api/profil")
@RequiredArgsConstructor
public class ProfilRestController {

    private final ProfilService profilService;

    @GetMapping
    public ProfilDto profil(@AuthenticationPrincipal Jwt jwt) {
        return profilService.profil(identifiant(jwt), role(jwt));
    }

    @PutMapping("/mot-de-passe")
    public ResponseEntity<Void> changerMotDePasse(@AuthenticationPrincipal Jwt jwt,
                                                  @Valid @RequestBody MotDePasseDto dto) {
        profilService.changerMotDePasse(identifiant(jwt), role(jwt), dto.ancien(), dto.nouveau());
        return ResponseEntity.noContent().build();
    }

    private Long identifiant(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    private Role role(Jwt jwt) {
        return Role.valueOf(jwt.getClaimAsString("role"));
    }
}
