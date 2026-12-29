package com.iit.gestion_stages.dto;

import com.iit.gestion_stages.entity.enums.TypeNotification;

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        TypeNotification type,
        String message,
        Long stageId,
        boolean lue,
        LocalDateTime dateCreation
) {}
