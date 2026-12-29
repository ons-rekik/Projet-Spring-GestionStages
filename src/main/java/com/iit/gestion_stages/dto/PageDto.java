package com.iit.gestion_stages.dto;

import java.util.List;

/** Une page de résultats, avec de quoi construire la pagination (page numérotée à partir de 1). */
public record PageDto<T>(
        List<T> contenu,
        int page,
        int taille,
        long totalElements,
        int totalPages
) {

    public static final int TAILLE_PAR_DEFAUT = 10;
    public static final int TAILLE_MAX = 100;

    /** Découpe une liste déjà filtrée et triée ; une page hors limites est ramenée dans les limites. */
    public static <T> PageDto<T> de(List<T> elements, int page, int taille) {
        int t = taille < 1 ? TAILLE_PAR_DEFAUT : Math.min(taille, TAILLE_MAX);
        int total = elements.size();
        int pages = (int) Math.ceil(total / (double) t);
        int p = pages == 0 ? 1 : Math.min(Math.max(page, 1), pages);
        int debut = Math.min((p - 1) * t, total);
        int fin = Math.min(debut + t, total);
        return new PageDto<>(List.copyOf(elements.subList(debut, fin)), p, t, total, pages);
    }
}
