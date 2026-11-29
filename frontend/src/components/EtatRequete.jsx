export default function EtatRequete({ chargement, erreur, onRecharger, children }) {
    if (chargement) {
        return <div className="etat-chargement" role="status">Chargement…</div>
    }
    if (erreur) {
        return (
            <div className="alerte-erreur" role="alert">
                {erreur}{' '}
                {onRecharger && <button className="btn btn-outline btn-sm" onClick={onRecharger}>Réessayer</button>}
            </div>
        )
    }
    return children
}