package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.EtudiantDto;
import com.iit.gestion_stages.dto.StageDto;
import com.iit.gestion_stages.entity.enums.StatutStage;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Recherche et filtres appliqués en mémoire sur des listes déjà chargées.
 * La casse et les accents sont ignorés : « elise » trouve « Élise ».
 */
public final class Recherche {

    private Recherche() {
    }

    public static String normaliser(String texte) {
        if (texte == null) {
            return "";
        }
        return Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    /** Vrai si chaque mot de la recherche figure dans l'un des champs. Une recherche vide accepte tout. */
    public static boolean contient(String recherche, String... champs) {
        String q = normaliser(recherche);
        if (q.isEmpty()) {
            return true;
        }
        StringBuilder texte = new StringBuilder();
        for (String champ : champs) {
            texte.append(normaliser(champ)).append(' ');
        }
        for (String mot : q.split("\\s+")) {
            if (!texte.toString().contains(mot)) {
                return false;
            }
        }
        return true;
    }

    /** Un filtre vide ne filtre rien ; sinon la valeur doit être identique (casse et accents ignorés). */
    public static boolean memeValeur(String filtre, String valeur) {
        return filtre == null || filtre.isBlank() || normaliser(filtre).equals(normaliser(valeur));
    }

    /** Stages les plus récents d'abord. */
    public static List<StageDto> stages(List<StageDto> stages, String recherche, StatutStage statut,
                                        Long encadrantId, boolean sansEncadrant, String annee) {
        return stages.stream()
                .filter(s -> statut == null || s.statut() == statut)
                .filter(s -> encadrantId == null || encadrantId.equals(s.encadrantId()))
                .filter(s -> !sansEncadrant || s.encadrantId() == null)
                .filter(s -> annee == null || annee.isBlank() || annee.equals(s.anneeUniversitaire()))
                .filter(s -> contient(recherche, s.sujet(), s.etudiantNomComplet(),
                        s.encadrantNomComplet(), s.entrepriseNom()))
                .sorted(Comparator.comparing(StageDto::id).reversed())
                .toList();
    }

    /** Étudiants par ordre alphabétique (nom puis prénom). */
    public static List<EtudiantDto> etudiants(List<EtudiantDto> etudiants, String recherche,
                                              String filiere, String niveau) {
        return etudiants.stream()
                .filter(e -> memeValeur(filiere, e.filiere()))
                .filter(e -> memeValeur(niveau, e.niveau()))
                .filter(e -> contient(recherche, e.nom(), e.prenom(), e.email(), e.matricule(), e.filiere()))
                .sorted(Comparator.comparing((EtudiantDto e) -> normaliser(e.nom()))
                        .thenComparing(e -> normaliser(e.prenom())))
                .toList();
    }
}
