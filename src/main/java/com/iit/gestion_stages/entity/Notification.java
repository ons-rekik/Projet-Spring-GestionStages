package com.iit.gestion_stages.entity;

import com.iit.gestion_stages.entity.enums.Role;
import com.iit.gestion_stages.entity.enums.TypeNotification;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
@Getter @Setter @NoArgsConstructor
public class Notification {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TypeNotification type;

    @Column(length = 500)
    private String message;

    /**
     * Rempli si la notification vise une personne précise (enseignant, étudiant).
     * Pas de clé étrangère : l'admin n'est pas en base.
     */
    private Long destinataireId;

    /** Rempli si la notification vise tout un rôle (ex. ADMIN). */
    @Enumerated(EnumType.STRING)
    private Role destinataireRole;

    private Long stageId;

    private boolean lue = false;

    private LocalDateTime dateCreation = LocalDateTime.now();
}