package com.iit.gestion_stages.dto;

import java.util.Map;

/** Messages non lus de l'utilisateur connecté : total et détail par stage (seuls les stages avec des non lus). */
public record MessagesNonLusDto(long total, Map<Long, Long> parStage) {}
