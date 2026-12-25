import { useState } from 'react'
import { api } from '../api/client.js'

/** Télécharge un export CSV protégé (le jeton est envoyé) et affiche l'erreur éventuelle. */
export default function BoutonExport({ url, nom, libelle = 'Exporter (CSV)' }) {
    const [occupe, setOccupe] = useState(false)
    const [erreur, setErreur] = useState('')

    const exporter = async () => {
        setOccupe(true)
        setErreur('')
        try {
            await api.telecharger(url, nom)
        } catch (err) {
            setErreur(err.message)
        } finally {
            setOccupe(false)
        }
    }

    return (
        <>
            <button type="button" className="btn btn-contour" onClick={exporter} disabled={occupe}>
                {occupe ? 'Export en cours…' : libelle}
            </button>
            {erreur && <span className="erreur-export" role="alert">{erreur}</span>}
        </>
    )
}
