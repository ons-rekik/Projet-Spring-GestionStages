package com.iit.gestion_stages.service;

import java.time.LocalDate;

/** Année universitaire d'un stage : de septembre à août (ex. un stage commencé en mars 2027 → « 2026/2027 »). */
public final class AnneeUniversitaire {

    private AnneeUniversitaire() {
    }

    public static String depuis(LocalDate date) {
        if (date == null) {
            return null;
        }
        int debut = date.getMonthValue() >= 9 ? date.getYear() : date.getYear() - 1;
        return debut + "/" + (debut + 1);
    }
}
