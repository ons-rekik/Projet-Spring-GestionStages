import { useState } from 'react'

export function useEnvoi() {
    const [occupe, setOccupe] = useState(false)
    const [erreur, setErreur] = useState(null)

    const envoyer = async (action, onSucces) => {
        setOccupe(true)
        setErreur(null)
        try {
            await action()
            onSucces()
        } catch (err) {
            setErreur(err)
            setOccupe(false)
        }
    }
    return { occupe, erreur, envoyer }
}