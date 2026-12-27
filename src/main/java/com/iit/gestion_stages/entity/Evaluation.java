package com.iit.gestion_stages.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Getter @Setter @NoArgsConstructor
public class Evaluation {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "stage_id", nullable = false, unique = true)
    private Stage stage;

    @NotNull @DecimalMin("0") @DecimalMax("20")
    private Double note;

    @Size(max = 1000)
    @Column(length = 1000)
    private String appreciation;

    private LocalDate dateEvaluation = LocalDate.now();
}