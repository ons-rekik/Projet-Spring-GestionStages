package com.iit.gestion_stages.service;

import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Stockage des fichiers déposés par les étudiants (livrables) dans un dossier du serveur.
 * Le nom sur le disque est généré (UUID) : le nom envoyé par l'utilisateur ne sert jamais de chemin.
 */
@Service
public class StockageFichierService {

    public static final long TAILLE_MAX = 10L * 1024 * 1024;
    private static final int NOM_MAX = 150;
    private static final Set<String> EXTENSIONS =
            Set.of("pdf", "doc", "docx", "ppt", "pptx", "zip", "png", "jpg", "jpeg");

    private static final Logger log = LoggerFactory.getLogger(StockageFichierService.class);

    private final Path racine;

    public StockageFichierService(@Value("${app.upload.dir:uploads}") String dossier) {
        this.racine = Path.of(dossier).toAbsolutePath().normalize();
    }

    /** Résultat d'un enregistrement : nom d'origine, type, taille et chemin relatif au dossier racine. */
    public record FichierStocke(String nom, String type, long taille, String chemin) {}

    public FichierStocke enregistrer(Long stageId, MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new BusinessException("Choisissez un fichier à déposer");
        }
        if (fichier.getSize() > TAILLE_MAX) {
            throw new BusinessException("Fichier trop volumineux : 10 Mo maximum");
        }
        String nom = nomAffichable(fichier.getOriginalFilename());
        String extension = extension(nom);
        if (!EXTENSIONS.contains(extension)) {
            throw new BusinessException("Type de fichier non autorisé : PDF, Word, PowerPoint, ZIP ou image uniquement");
        }

        String chemin = stageId + "/" + UUID.randomUUID() + "." + extension;
        Path cible = resoudre(chemin);
        try {
            Files.createDirectories(cible.getParent());
            try (InputStream flux = fichier.getInputStream()) {
                Files.copy(flux, cible);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible d'enregistrer le fichier", e);
        }
        return new FichierStocke(nom, fichier.getContentType(), fichier.getSize(), chemin);
    }

    public Resource charger(String chemin) {
        Path fichier = resoudre(chemin);
        if (!Files.isReadable(fichier)) {
            throw new ResourceNotFoundException("Le fichier est introuvable sur le serveur");
        }
        return new FileSystemResource(fichier);
    }

    /** Suppression « au mieux » : un fichier déjà absent n'est pas une erreur. */
    public void supprimer(String chemin) {
        try {
            Files.deleteIfExists(resoudre(chemin));
        } catch (IOException | BusinessException e) {
            log.warn("Fichier {} non supprimé : {}", chemin, e.getMessage());
        }
    }

    private Path resoudre(String chemin) {
        Path resolu = racine.resolve(chemin).normalize();
        if (!resolu.startsWith(racine)) {
            throw new BusinessException("Chemin de fichier invalide");
        }
        return resolu;
    }

    private static String nomAffichable(String original) {
        String nom = original == null ? "" : original.replace('\\', '/');
        nom = nom.substring(nom.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (nom.isEmpty()) {
            throw new BusinessException("Le nom du fichier est invalide");
        }
        if (nom.length() > NOM_MAX) {
            throw new BusinessException("Le nom du fichier est trop long (" + NOM_MAX + " caractères maximum)");
        }
        return nom;
    }

    private static String extension(String nom) {
        int point = nom.lastIndexOf('.');
        if (point < 0 || point == nom.length() - 1) {
            return "";
        }
        return nom.substring(point + 1).toLowerCase(Locale.ROOT);
    }
}
