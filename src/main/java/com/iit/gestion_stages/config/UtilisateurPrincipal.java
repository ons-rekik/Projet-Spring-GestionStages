package com.iit.gestion_stages.config;

import com.iit.gestion_stages.dto.UtilisateurConnecteDto;
import com.iit.gestion_stages.entity.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public record UtilisateurPrincipal(
        Long id,
        String nom,
        String prenom,
        String email,
        String motDePasse,
        Role role
) implements UserDetails {

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return motDePasse;
    }

    @Override
    public String getUsername() {
        return email;
    }

    public UtilisateurConnecteDto versDto() {
        return new UtilisateurConnecteDto(id, nom, prenom, email, role);
    }
}