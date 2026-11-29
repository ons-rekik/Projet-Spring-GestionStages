package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.ConnexionDto;
import com.iit.gestion_stages.dto.ConnexionReponseDto;
import com.iit.gestion_stages.dto.UtilisateurConnecteDto;
import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthRestController {

    private final AuthService authService;

    @PostMapping("/connexion")
    public ConnexionReponseDto connexion(@Valid @RequestBody ConnexionDto dto) {
        return authService.connecter(dto);
    }

    @GetMapping("/moi")
    public UtilisateurConnecteDto moi(@AuthenticationPrincipal Jwt jwt) {
        return new UtilisateurConnecteDto(
                Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("nom"),
                jwt.getClaimAsString("prenom"),
                jwt.getClaimAsString("email"),
                Role.valueOf(jwt.getClaimAsString("role")));
    }
}