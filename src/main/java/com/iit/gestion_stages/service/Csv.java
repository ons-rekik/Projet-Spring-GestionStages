package com.iit.gestion_stages.service;

import java.util.ArrayList;
import java.util.List;

/** Lecture et écriture de CSV (séparateur point-virgule, comme Excel en français). */
final class Csv {

    static final char SEPARATEUR = ';';
    static final String BOM = "\uFEFF";
    static final String FIN_DE_LIGNE = "\r\n";

    private Csv() {}

    /** Écrit une cellule : guillemets si besoin, et neutralise les formules (=, +, -, @) ouvertes par Excel. */
    static String cellule(String valeur) {
        if (valeur == null) {
            return "";
        }
        String texte = valeur;
        if (!texte.isEmpty() && "=+-@\t\r".indexOf(texte.charAt(0)) >= 0) {
            texte = "'" + texte;
        }
        boolean entoure = texte.indexOf(SEPARATEUR) >= 0 || texte.indexOf('"') >= 0
                || texte.indexOf('\n') >= 0 || texte.indexOf('\r') >= 0;
        if (entoure) {
            return "\"" + texte.replace("\"", "\"\"") + "\"";
        }
        return texte;
    }

    static String ligne(String... cellules) {
        StringBuilder ligne = new StringBuilder();
        for (int i = 0; i < cellules.length; i++) {
            if (i > 0) {
                ligne.append(SEPARATEUR);
            }
            ligne.append(cellule(cellules[i]));
        }
        return ligne.toString();
    }

    /** Découpe une ligne en cellules en respectant les guillemets. */
    static List<String> decouper(String ligne, char separateur) {
        List<String> cellules = new ArrayList<>();
        StringBuilder courante = new StringBuilder();
        boolean entreGuillemets = false;
        for (int i = 0; i < ligne.length(); i++) {
            char c = ligne.charAt(i);
            if (entreGuillemets) {
                if (c == '"' && i + 1 < ligne.length() && ligne.charAt(i + 1) == '"') {
                    courante.append('"');
                    i++;
                } else if (c == '"') {
                    entreGuillemets = false;
                } else {
                    courante.append(c);
                }
            } else if (c == '"') {
                entreGuillemets = true;
            } else if (c == separateur) {
                cellules.add(courante.toString().trim());
                courante.setLength(0);
            } else {
                courante.append(c);
            }
        }
        cellules.add(courante.toString().trim());
        return cellules;
    }
}
