package com.iit.gestion_stages.entity;

import com.iit.gestion_stages.entity.enums.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class Message {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Stage stage;

    private Long auteurId;

    @Enumerated(EnumType.STRING)
    private Role auteurRole;

    @NotBlank @Size(max = 1000)
    @Column(length = 1000)
    private String contenu;

    private LocalDateTime dateEnvoi = LocalDateTime.now();

    private boolean lu = false;
}