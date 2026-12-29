import { useState } from 'react'

/**
 * Validation des étapes terminées : on glisse une carte vers « Valider » ou « À corriger ».
 * Les boutons de chaque carte font la même chose (clavier, téléphone : le glisser-déposer
 * du navigateur ne fonctionne pas au doigt).
 */
export default function ValidationEtapes({ etapes, onOuvrir, onValider, onCorriger }) {
    const [glisseId, setGlisseId] = useState(null)
    const [survol, setSurvol] = useState(null)

    if (etapes.length === 0) return null

    const debut = (e, etape) => {
        e.dataTransfer.setData('text/plain', String(etape.id))
        e.dataTransfer.effectAllowed = 'move'
        setGlisseId(etape.id)
    }
    const fin = () => {
        setGlisseId(null)
        setSurvol(null)
    }
    const zone = (nom, action) => ({
        onDragOver: (e) => {
            e.preventDefault()
            e.dataTransfer.dropEffect = 'move'
        },
        onDragEnter: (e) => {
            e.preventDefault()
            setSurvol(nom)
        },
        onDragLeave: (e) => {
            if (!e.currentTarget.contains(e.relatedTarget)) setSurvol(null)
        },
        onDrop: (e) => {
            e.preventDefault()
            const id = Number(e.dataTransfer.getData('text/plain'))
            const etape = etapes.find((x) => x.id === id)
            fin()
            if (etape) action(etape)
        },
    })

    return (
        <section className="panneau">
            <h2>Validation des étapes</h2>
            <p className="sous">Glissez une étape terminée vers « Valider » ou « À corriger ».</p>

            <div className="dnd">
                <div>
                    <h3>À VALIDER ({etapes.length})</h3>
                    {etapes.map((e) => (
                        <div key={e.id} className={`carte-etape${glisseId === e.id ? ' glisse' : ''}`}
                             draggable onDragStart={(ev) => debut(ev, e)} onDragEnd={fin}>
                            <span className="poignee" aria-hidden="true">⋮⋮</span>
                            <div className="corps-carte">
                                <b>{e.titre}</b>
                                <small>{e.description || 'Déclarée terminée par l’étudiant'}</small>
                                <div className="actions-carte">
                                    <button type="button" className="mini" onClick={() => onOuvrir(e)}>Ouvrir</button>
                                    <button type="button" className="mini mini-ok" onClick={() => onValider(e)}>Valider</button>
                                    <button type="button" className="mini mini-corriger" onClick={() => onCorriger(e)}>Corriger</button>
                                </div>
                            </div>
                        </div>
                    ))}
                </div>

                <div>
                    <h3>VALIDER</h3>
                    <div className={`zone zone-valider${survol === 'valider' ? ' survol' : ''}`} {...zone('valider', onValider)}>
                        <span className="gros" aria-hidden="true">✓</span>
                        <b>Déposez ici pour valider</b>
                        <small>L’étape sera verrouillée</small>
                    </div>
                </div>

                <div>
                    <h3>À CORRIGER</h3>
                    <div className={`zone zone-corriger${survol === 'corriger' ? ' survol' : ''}`} {...zone('corriger', onCorriger)}>
                        <span className="gros" aria-hidden="true">↺</span>
                        <b>Déposez ici pour demander une correction</b>
                        <small>Vous écrirez un message à l’étudiant</small>
                    </div>
                </div>
            </div>

            <p className="astuce">
                Astuce : les boutons « Valider » et « Corriger » de chaque carte font la même chose, au clavier ou sur téléphone.
            </p>
        </section>
    )
}
