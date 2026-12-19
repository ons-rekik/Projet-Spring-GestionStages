package com.iit.gestion_stages.entity;

import com.iit.gestion_stages.entity.enums.StatutDemande;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "demande_encadrement",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_demande_stage_tour_ordre",
                columnNames = {"stage_id", "tour", "ordre"}))
@Getter @Setter @NoArgsConstructor
public class DemandeEncadrement {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "stage_id")
    private Stage stage;

    @ManyToOne(optional = false)
    @JoinColumn(name = "enseignant_id")
    private Enseignant enseignant;

    /** 1 = premier sollicité, 2 = second. */
    private int ordre;

    /** 1 = premier couple choisi par l'admin, 2 = après double refus, etc. */
    private int tour = 1;

    @Enumerated(EnumType.STRING)
    private StatutDemande statut = StatutDemande.EN_FILE;

    private LocalDateTime dateEnvoi;
    private LocalDateTime dateReponse;

    /** Facultatif. */
    @Column(length = 500)
    private String motifRefus;
}