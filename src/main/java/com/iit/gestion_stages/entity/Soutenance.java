package com.iit.gestion_stages.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "soutenance")
@Getter @Setter @NoArgsConstructor
public class Soutenance {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "stage_id", unique = true)
    private Stage stage;

    private LocalDateTime dateHeure;

    private int dureeMinutes = 45;

    private String salle;

    @ManyToOne
    @JoinColumn(name = "president_id")
    private Enseignant president;

    @ManyToOne
    @JoinColumn(name = "rapporteur_id")
    private Enseignant rapporteur;

    // Le 3e membre du jury est l'encadrant : stage.getEncadrant().
}