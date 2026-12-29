import { useCallback, useState } from 'react'
import { api } from '../api/client.js'
import Champ from '../components/Champ.jsx'
import EtatRequete from '../components/EtatRequete.jsx'
import { useRequete } from '../hooks/useRequete.js'
import { initiales } from '../utils/format.js'

const LIBELLE_ROLE = { ADMIN: 'Administrateur', ENSEIGNANT: 'Enseignant', ETUDIANT: 'Étudiant' }

/** Niveau de robustesse indicatif : 0 (vide) à 3 (fort). Le serveur impose seulement 8 caractères. */
function robustesse(mdp) {
    if (mdp.length < 8) return 0
    const classes = [/[a-z]/, /[A-Z]/, /\d/, /[^A-Za-z0-9]/].filter((r) => r.test(mdp)).length
    if (mdp.length >= 12 && classes >= 3) return 3
    if (classes >= 3 || mdp.length >= 12) return 2
    return 1
}

const LIBELLE_FORCE = ['', 'Faible', 'Bon', 'Fort']

export default function Profil() {
    const charger = useCallback(() => api.get('/profil'), [])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Mon profil</h1>
                    <p>{donnees?.role === 'ADMIN' ? 'Compte administrateur de la plateforme' : 'Vos informations et la sécurité de votre compte'}</p>
                </div>
            </section>
            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <div className="grille-profil">
                        <Informations profil={donnees} />
                        {donnees.role === 'ADMIN' ? <MotDePasseAdmin /> : <MotDePasse />}
                    </div>
                )}
            </EtatRequete>
        </>
    )
}

function Informations({ profil }) {
    const nomComplet = profil.role === 'ADMIN' ? 'Administration' : `${profil.prenom} ${profil.nom}`
    const lignes = {
        ETUDIANT: [
            ['Matricule', profil.matricule],
            ['Filière', profil.filiere],
            ['Niveau', profil.niveau],
            ['Encadrant', profil.encadrant],
            ['Entreprise', profil.entreprise],
        ],
        ENSEIGNANT: [
            ['Spécialité', profil.specialite],
            ['Département', profil.departement],
        ],
        ADMIN: [
            ['Rôle', 'Administrateur'],
            ['Accès', 'Toute la plateforme'],
        ],
    }[profil.role] ?? []

    return (
        <section className="panneau">
            <div className="profil-entete">
                <span className="avatar-profil" aria-hidden="true">
                    {profil.role === 'ADMIN' ? 'AD' : initiales(nomComplet)}
                </span>
                <div>
                    <h2>{nomComplet}</h2>
                    <p className="meta">{profil.email}</p>
                    <span className="puce-role">{LIBELLE_ROLE[profil.role]}</span>
                </div>
            </div>
            <dl className="liste-infos">
                {lignes.map(([libelle, valeur]) => (
                    <div key={libelle}>
                        <dt>{libelle}</dt>
                        <dd>{valeur || '—'}</dd>
                    </div>
                ))}
            </dl>
            {profil.role !== 'ADMIN' && (
                <p className="alerte-info">Ces informations sont gérées par l’administration. Pour les corriger, contactez-la.</p>
            )}
        </section>
    )
}

function ChampMotDePasse({ id, libelle, valeur, onChange, autoComplete, message, jauge }) {
    const [visible, setVisible] = useState(false)
    return (
        <Champ id={id} libelle={libelle} message={message}>
            <div className="champ-mdp">
                <input
                    id={id}
                    type={visible ? 'text' : 'password'}
                    value={valeur}
                    onChange={(e) => onChange(e.target.value)}
                    autoComplete={autoComplete}
                />
                <button
                    type="button"
                    className="oeil"
                    aria-label={visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe'}
                    aria-pressed={visible}
                    onClick={() => setVisible((v) => !v)}
                >
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                        <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
                        <circle cx="12" cy="12" r="3" />
                        {visible && <path d="M3 3l18 18" />}
                    </svg>
                </button>
            </div>
            {jauge}
        </Champ>
    )
}

function Regle({ ok, texte }) {
    return (
        <li className={ok ? 'ok' : ''}>
            <span className="coche" aria-hidden="true">{ok ? '✓' : ''}</span>
            {texte}
            <span className="visuellement-cache">{ok ? ' : respectée' : ' : non respectée'}</span>
        </li>
    )
}

function MotDePasse() {
    const [ancien, setAncien] = useState('')
    const [nouveau, setNouveau] = useState('')
    const [confirmation, setConfirmation] = useState('')
    const [occupe, setOccupe] = useState(false)
    const [erreur, setErreur] = useState('')
    const [reussi, setReussi] = useState(false)

    const longueurOk = nouveau.length >= 8
    const differentOk = nouveau.length > 0 && nouveau !== ancien
    const confirmationOk = nouveau.length > 0 && nouveau === confirmation
    const pret = ancien.length > 0 && longueurOk && differentOk && confirmationOk
    const force = robustesse(nouveau)

    const reinitialiser = () => {
        setAncien('')
        setNouveau('')
        setConfirmation('')
        setErreur('')
    }

    const enregistrer = async (e) => {
        e.preventDefault()
        if (!pret || occupe) return
        setOccupe(true)
        setErreur('')
        setReussi(false)
        try {
            await api.put('/profil/mot-de-passe', { ancien, nouveau })
            reinitialiser()
            setReussi(true)
        } catch (err) {
            setErreur(err.message)
        } finally {
            setOccupe(false)
        }
    }

    return (
        <section className="panneau">
            <h2>Changer mon mot de passe</h2>
            <p className="sous">Choisissez un mot de passe que vous n’utilisez pas ailleurs.</p>
            <form className="formulaire-mdp" onSubmit={enregistrer} noValidate>
                <ChampMotDePasse id="mdp-actuel" libelle="Mot de passe actuel" valeur={ancien}
                    onChange={setAncien} autoComplete="current-password" />
                <ChampMotDePasse id="mdp-nouveau" libelle="Nouveau mot de passe" valeur={nouveau}
                    onChange={setNouveau} autoComplete="new-password"
                    jauge={nouveau && (
                        <div className="jauge" role="status">
                            <div className="jauge-barres" aria-hidden="true">
                                {[1, 2, 3].map((n) => <span key={n} className={n <= force ? `plein f${force}` : ''} />)}
                            </div>
                            <span>{force === 0 ? 'Trop court' : LIBELLE_FORCE[force]}</span>
                        </div>
                    )} />
                <ChampMotDePasse id="mdp-confirmation" libelle="Confirmer le nouveau mot de passe"
                    valeur={confirmation} onChange={setConfirmation} autoComplete="new-password"
                    message={confirmation && !confirmationOk ? 'Les deux mots de passe sont différents' : ''} />

                <ul className="regles-mdp" aria-label="Règles du mot de passe">
                    <Regle ok={longueurOk} texte="8 caractères minimum" />
                    <Regle ok={differentOk} texte="Différent du mot de passe actuel" />
                    <Regle ok={confirmationOk} texte="Confirmation identique" />
                </ul>

                {erreur && <div className="alerte-erreur" role="alert">{erreur}</div>}
                {reussi && <div className="alerte-ok" role="status">Votre mot de passe a été modifié.</div>}

                <div className="actions-mdp">
                    <button type="submit" className="btn btn-primary" disabled={!pret || occupe}>
                        {occupe ? 'Enregistrement…' : 'Enregistrer le mot de passe'}
                    </button>
                    <button type="button" className="btn btn-outline" onClick={() => { reinitialiser(); setReussi(false) }}>
                        Annuler
                    </button>
                </div>
                <p className="alerte-attention">
                    Vous restez connecté(e) sur cet appareil. Une session ouverte ailleurs reste valable jusqu’à son expiration.
                </p>
            </form>
        </section>
    )
}

function MotDePasseAdmin() {
    return (
        <section className="panneau">
            <h2>Mot de passe</h2>
            <p className="sous">Le compte administrateur n’est pas stocké en base de données.</p>
            <div className="alerte-attention gros">
                Son mot de passe est défini dans la configuration du serveur (variable <b>ADMIN_PASSWORD</b>).
                Pour le changer, modifiez cette variable puis redémarrez l’application.
            </div>
        </section>
    )
}
