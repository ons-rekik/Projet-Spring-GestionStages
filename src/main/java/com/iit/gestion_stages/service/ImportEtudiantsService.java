package com.iit.gestion_stages.service;

import com.iit.gestion_stages.dto.ImportResultatDto;
import com.iit.gestion_stages.entity.Etudiant;
import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.repository.EnseignantRepository;
import com.iit.gestion_stages.repository.EtudiantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Import d'étudiants depuis un fichier CSV (colonnes : nom, prénom, e-mail, matricule, filière, niveau).
 * Les lignes valides sont créées, les autres sont signalées avec leur numéro et leur motif.
 */
@Service
@RequiredArgsConstructor
public class ImportEtudiantsService {

    public static final int MAX_LIGNES = 200;
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s;,]+@[^@\\s;,]+\\.[^@\\s;,]+$");
    private static final SecureRandom ALEA = new SecureRandom();

    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final PasswordEncoder passwordEncoder;

    public static String modele() {
        return Csv.BOM + Csv.ligne("nom", "prenom", "email", "matricule", "filiere", "niveau") + Csv.FIN_DE_LIGNE
                + Csv.ligne("Exemple", "Prénom", "prenom.exemple@iit.tn", "M0000-000", "Génie logiciel", "3e année")
                + Csv.FIN_DE_LIGNE;
    }

    /** Un export Excel « CSV UTF-8 » est en UTF-8 ; un CSV Excel classique est en Windows-1252. */
    public static String lireTexte(byte[] octets) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(octets)).toString();
        } catch (CharacterCodingException e) {
            return new String(octets, Charset.forName("windows-1252"));
        }
    }

    @Transactional
    public ImportResultatDto importer(String contenu) {
        String texte = contenu == null ? "" : contenu.replace(Csv.BOM, "");
        List<String> lignes = new ArrayList<>(List.of(texte.split("\\r?\\n", -1)));
        lignes.removeIf(String::isBlank);
        if (lignes.isEmpty()) {
            throw new BusinessException("Le fichier est vide");
        }

        char separateur = detecterSeparateur(lignes.get(0));
        int[] colonnes = repererColonnes(Csv.decouper(lignes.get(0), separateur));
        List<String> donnees = lignes.subList(1, lignes.size());
        if (donnees.isEmpty()) {
            throw new BusinessException("Le fichier ne contient aucun étudiant sous la ligne d'en-tête");
        }
        if (donnees.size() > MAX_LIGNES) {
            throw new BusinessException("Fichier trop long : " + MAX_LIGNES + " étudiants maximum par import");
        }

        List<ImportResultatDto.Compte> comptes = new ArrayList<>();
        List<ImportResultatDto.Erreur> erreurs = new ArrayList<>();
        Set<String> dejaVus = new HashSet<>();

        for (int i = 0; i < donnees.size(); i++) {
            int numero = i + 2; // numéro de ligne dans le fichier (1 = en-tête)
            List<String> cellules = Csv.decouper(donnees.get(i), separateur);
            String nom = valeur(cellules, colonnes[0]);
            String prenom = valeur(cellules, colonnes[1]);
            String email = valeur(cellules, colonnes[2]);

            String probleme = verifier(nom, prenom, email, dejaVus);
            if (probleme != null) {
                erreurs.add(new ImportResultatDto.Erreur(numero, probleme));
                continue;
            }
            dejaVus.add(email.toLowerCase(Locale.ROOT));

            String motDePasse = genererMotDePasse();
            Etudiant etudiant = new Etudiant();
            etudiant.setNom(nom);
            etudiant.setPrenom(prenom);
            etudiant.setEmail(email);
            etudiant.setMotDePasse(passwordEncoder.encode(motDePasse));
            etudiant.setMatricule(valeur(cellules, colonnes[3]));
            etudiant.setFiliere(valeur(cellules, colonnes[4]));
            etudiant.setNiveau(valeur(cellules, colonnes[5]));
            etudiantRepository.save(etudiant);
            comptes.add(new ImportResultatDto.Compte(prenom, nom, email, motDePasse));
        }
        return new ImportResultatDto(donnees.size(), comptes.size(), comptes, erreurs);
    }

    private String verifier(String nom, String prenom, String email, Set<String> dejaVus) {
        if (nom.isEmpty() || prenom.isEmpty() || email.isEmpty()) {
            return "Nom, prénom et e-mail sont obligatoires";
        }
        if (!EMAIL.matcher(email).matches()) {
            return "E-mail invalide : " + email;
        }
        if (dejaVus.contains(email.toLowerCase(Locale.ROOT))) {
            return "E-mail en double dans le fichier : " + email;
        }
        if (etudiantRepository.findByEmail(email).isPresent() || enseignantRepository.findByEmail(email).isPresent()) {
            return "E-mail déjà utilisé : " + email;
        }
        return null;
    }

    private char detecterSeparateur(String entete) {
        long pointsVirgules = entete.chars().filter(c -> c == ';').count();
        long virgules = entete.chars().filter(c -> c == ',').count();
        long tabulations = entete.chars().filter(c -> c == '\t').count();
        if (tabulations > pointsVirgules && tabulations > virgules) {
            return '\t';
        }
        return virgules > pointsVirgules ? ',' : ';';
    }

    /** Retourne les index de nom, prénom, e-mail, matricule, filière, niveau (-1 si absente). */
    private int[] repererColonnes(List<String> entete) {
        String[] attendues = {"nom", "prenom", "email", "matricule", "filiere", "niveau"};
        int[] index = new int[attendues.length];
        for (int k = 0; k < attendues.length; k++) {
            index[k] = -1;
            for (int i = 0; i < entete.size(); i++) {
                if (normaliser(entete.get(i)).equals(attendues[k])) {
                    index[k] = i;
                }
            }
        }
        List<String> manquantes = new ArrayList<>();
        String[] libelles = {"nom", "prenom", "email"};
        for (int k = 0; k < libelles.length; k++) {
            if (index[k] < 0) {
                manquantes.add(libelles[k]);
            }
        }
        if (!manquantes.isEmpty()) {
            throw new BusinessException("Colonnes obligatoires manquantes dans l'en-tête : " + String.join(", ", manquantes));
        }
        return index;
    }

    private String normaliser(String texte) {
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    private String valeur(List<String> cellules, int index) {
        return index >= 0 && index < cellules.size() ? cellules.get(index).trim() : "";
    }

    private String genererMotDePasse() {
        StringBuilder mdp = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            mdp.append(ALPHABET.charAt(ALEA.nextInt(ALPHABET.length())));
        }
        return mdp.toString();
    }
}
