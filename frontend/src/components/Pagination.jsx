const TAILLES = [10, 20, 50]

/** Numéros à afficher : première, dernière et voisines de la page courante, séparées par des points. */
function numeros(page, total) {
    const retenus = [...new Set([1, total, page - 1, page, page + 1])]
        .filter((n) => n >= 1 && n <= total)
        .sort((a, b) => a - b)
    const liste = []
    retenus.forEach((n, i) => {
        if (i > 0 && n - retenus[i - 1] > 1) liste.push(`points-${n}`)
        liste.push(n)
    })
    return liste
}

export default function Pagination({ page, totalPages, totalElements, taille, onPage, onTaille }) {
    if (totalElements === 0) return null
    const debut = (page - 1) * taille + 1
    const fin = Math.min(page * taille, totalElements)

    return (
        <div className="pagination">
            <span className="resume" role="status">Affichage {debut} à {fin} sur {totalElements}</span>
            {totalPages > 1 && (
                <nav aria-label="Pagination">
                    <button type="button" className="page-btn" disabled={page <= 1} onClick={() => onPage(page - 1)}>
                        ‹ Précédent
                    </button>
                    {numeros(page, totalPages).map((n) => (typeof n === 'string'
                        ? <span key={n} className="page-points" aria-hidden="true">…</span>
                        : (
                            <button key={n} type="button" className="page-btn" onClick={() => onPage(n)}
                                    aria-current={n === page ? 'page' : undefined} aria-label={`Page ${n}`}>
                                {n}
                            </button>
                        )))}
                    <button type="button" className="page-btn" disabled={page >= totalPages} onClick={() => onPage(page + 1)}>
                        Suivant ›
                    </button>
                </nav>
            )}
            <div className="taille">
                <label htmlFor="taille-page">Par page</label>
                <select id="taille-page" value={taille} onChange={(e) => onTaille(Number(e.target.value))}>
                    {TAILLES.map((t) => <option key={t} value={t}>{t}</option>)}
                </select>
            </div>
        </div>
    )
}
