package com.iit.gestion_stages.dto;

import java.time.LocalDateTime;

/** Un rendez-vous du calendrier : réunion de suivi ou soutenance. */
public record EvenementDto(
        String type,
        String titre,
        String detail,
        LocalDateTime dateHeure,
        int dureeMinutes,
        String lieu,
        Long stageId
) {
    public static final String REUNION = "REUNION";
    public static final String SOUTENANCE = "SOUTENANCE";
}
