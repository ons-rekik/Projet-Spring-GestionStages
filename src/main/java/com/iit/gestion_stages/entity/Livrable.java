package com.iit.gestion_stages.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Getter @Setter @NoArgsConstructor
public class Livrable {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le titre est obligatoire")
    private String titre;

    /** Un livrable = un lien OU un fichier envoyé depuis le PC. */
    private String lien;

    private String nomFichier;
    private String typeFichier;
    private Long tailleFichier;
    private String cheminFichier;

    private LocalDate dateDepot = LocalDate.now();

    @ManyToOne(optional = false)
    private Stage stage;

    /** Facultatif : les anciens livrables n'ont pas d'étape. Étape supprimée = lien vidé. */
    @ManyToOne
    @JoinColumn(name = "etape_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private EtapeProgression etape;
}