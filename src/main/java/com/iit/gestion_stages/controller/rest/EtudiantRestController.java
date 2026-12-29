package com.iit.gestion_stages.controller.rest;

import com.iit.gestion_stages.dto.EtudiantCreateDto;
import com.iit.gestion_stages.dto.EtudiantDto;
import com.iit.gestion_stages.dto.FiltresEtudiantsDto;
import com.iit.gestion_stages.dto.PageDto;
import com.iit.gestion_stages.service.EtudiantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/etudiants")
@RequiredArgsConstructor
public class EtudiantRestController {

    private final EtudiantService etudiantService;

    @GetMapping
    public List<EtudiantDto> lister(@RequestParam(required = false) String filiere) {
        if (filiere != null && !filiere.isBlank()) {
            return etudiantService.listerParFiliere(filiere);
        }
        return etudiantService.lister();
    }

    @GetMapping("/recherche")
    public PageDto<EtudiantDto> rechercher(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) String filiere,
                                           @RequestParam(required = false) String niveau,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int taille) {
        return etudiantService.rechercher(q, filiere, niveau, page, taille);
    }

    @GetMapping("/filtres")
    public FiltresEtudiantsDto filtres() {
        return etudiantService.filtres();
    }

    @GetMapping("/{id}")
    public EtudiantDto obtenir(@PathVariable Long id) {
        return etudiantService.obtenir(id);
    }

    @PostMapping
    public ResponseEntity<EtudiantDto> creer(@Valid @RequestBody EtudiantCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(etudiantService.creer(dto));
    }

    @PutMapping("/{id}")
    public EtudiantDto modifier(@PathVariable Long id, @Valid @RequestBody EtudiantCreateDto dto) {
        return etudiantService.modifier(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        etudiantService.supprimer(id);
    }
}