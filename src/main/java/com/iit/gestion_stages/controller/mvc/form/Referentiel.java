package com.iit.gestion_stages.controller.mvc.form;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Même liste que frontend/src/utils/referentiel.js. */
public final class Referentiel {

    private Referentiel() {}

    public static Map<String, List<String>> niveauxParFiliere() {
        List<String> trois = List.of("1re année", "2e année", "3e année");
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("Cycle préparatoire", List.of("1re année", "2e année"));
        for (String f : List.of("Génie Civil", "Génie Informatique", "Génie Mécanique",
                "Génie Industriel", "Génie des Procédés")) {
            map.put(f, trois);
        }
        map.put("Architecture", List.of("1re année", "2e année", "3e année", "4e année", "5e année", "6e année"));
        for (String f : List.of("Licence Systèmes Électriques Intelligents & Énergies Renouvelables",
                "Licence Mécatronique & Systèmes Intelligents", "Licence Réseaux et Cybersécurité",
                "Licence Systèmes Embarqués & IoT", "Licence Big Data et Analyse de Données",
                "Licence Génie Logiciel et Systèmes Intelligents")) {
            map.put(f, trois);
        }
        map.put("Mastère", List.of("Mastère 1", "Mastère 2"));
        return map;
    }
}