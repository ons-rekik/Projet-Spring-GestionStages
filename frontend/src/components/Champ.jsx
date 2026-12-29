export default function Champ({ id, libelle, message, children }) {
    return (
        <div className={`champ${message ? ' invalide' : ''}`}>
            <label htmlFor={id}>{libelle}</label>
            {children}
            {message && <span className="msg-erreur">{message}</span>}
        </div>
    )
}