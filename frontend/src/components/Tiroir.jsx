import { useEffect } from 'react'

export default function Tiroir({ titre, sousTitre, onFermer, large = false, children }) {
    useEffect(() => {
        const touche = (e) => {
            if (e.key === 'Escape') onFermer()
        }
        document.addEventListener('keydown', touche)
        return () => document.removeEventListener('keydown', touche)
    }, [onFermer])

    return (
        <div className="voile" onClick={onFermer}>
            <div className={`tiroir${large ? ' tiroir-large' : ''}`} role="dialog" aria-modal="true" aria-labelledby="tiroir-titre"
                 onClick={(e) => e.stopPropagation()}>
                <div className="tiroir-tete">
                    <div>
                        <h2 id="tiroir-titre">{titre}</h2>
                        {sousTitre && <p className="sous">{sousTitre}</p>}
                    </div>
                    <button type="button" className="fermer" aria-label="Fermer" onClick={onFermer}>×</button>
                </div>
                {children}
            </div>
        </div>
    )
}