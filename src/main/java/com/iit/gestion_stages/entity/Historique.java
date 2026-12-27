package com.iit.gestion_stages.entity;

import com.iit.gestion_stages.entity.enums.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class Historique {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String action;
    private Long acteurId;

    @Enumerated(EnumType.STRING)
    private Role acteurRole;

    private Long stageId;

    @Size(max = 500)
    @Column(length = 500)
    private String description;

    private LocalDateTime date = LocalDateTime.now();
}