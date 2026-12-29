package com.iit.gestion_stages.dto;

import com.iit.gestion_stages.entity.enums.Role;

import java.time.LocalDateTime;

public record MessageDto(Long id, Long stageId, Long auteurId, Role auteurRole, String auteurNom,
                         String contenu, LocalDateTime dateEnvoi, boolean lu) {}
