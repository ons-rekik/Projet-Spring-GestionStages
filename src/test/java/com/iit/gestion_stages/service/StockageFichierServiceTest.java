package com.iit.gestion_stages.service;

import com.iit.gestion_stages.exception.BusinessException;
import com.iit.gestion_stages.service.StockageFichierService.FichierStocke;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Règles du dépôt de fichiers : taille, type, nom sûr, stockage et suppression. */
class StockageFichierServiceTest {

    @TempDir
    Path dossier;

    private StockageFichierService stockage;

    @BeforeEach
    void preparer() {
        stockage = new StockageFichierService(dossier.toString());
    }

    @Test
    void unFichierValideEstEnregistreRelisibleEtSupprimable() throws IOException {
        FichierStocke stocke = stockage.enregistrer(7L, fichier("Rapport v1.pdf", "contenu du rapport"));

        assertThat(stocke.nom()).isEqualTo("Rapport v1.pdf");
        assertThat(stocke.chemin()).startsWith("7/").endsWith(".pdf");
        assertThat(Files.readString(dossier.resolve(stocke.chemin()), StandardCharsets.UTF_8))
                .isEqualTo("contenu du rapport");
        assertThat(stockage.charger(stocke.chemin()).exists()).isTrue();

        stockage.supprimer(stocke.chemin());

        assertThat(Files.exists(dossier.resolve(stocke.chemin()))).isFalse();
    }

    @Test
    void leNomEnvoyeNeSertJamaisDeChemin() {
        FichierStocke unix = stockage.enregistrer(3L, fichier("../../etc/evil.pdf", "x"));
        FichierStocke windows = stockage.enregistrer(3L, fichier("C:\\Users\\yasmine\\rapport.pdf", "x"));

        assertThat(unix.nom()).isEqualTo("evil.pdf");
        assertThat(windows.nom()).isEqualTo("rapport.pdf");
        assertThat(dossier.resolve(unix.chemin()).normalize()).startsWith(dossier);
        assertThat(dossier.resolve(windows.chemin()).normalize()).startsWith(dossier);
    }

    @Test
    void plusDeDixMoEstRefuse() {
        MultipartFile enorme = new FauxFichier("projet.zip", new byte[]{1}, StockageFichierService.TAILLE_MAX + 1);

        assertThatThrownBy(() -> stockage.enregistrer(1L, enorme))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("10 Mo");
    }

    @Test
    void exactementDixMoEstAccepte() {
        MultipartFile limite = new FauxFichier("projet.zip", new byte[]{1}, StockageFichierService.TAILLE_MAX);

        assertThat(stockage.enregistrer(1L, limite).chemin()).endsWith(".zip");
    }

    @Test
    void unTypeNonAutoriseEstRefuse() {
        assertThatThrownBy(() -> stockage.enregistrer(1L, fichier("virus.exe", "x")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Type de fichier non autorisé");
        assertThatThrownBy(() -> stockage.enregistrer(1L, fichier("sans-extension", "x")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void unFichierVideEstRefuse() {
        assertThatThrownBy(() -> stockage.enregistrer(1L, fichier("vide.pdf", "")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Choisissez un fichier");
    }

    @Test
    void lAccesAUnCheminHorsDuDossierEstRefuse() {
        assertThatThrownBy(() -> stockage.charger("../secret.txt"))
                .isInstanceOf(BusinessException.class);
    }

    private static MultipartFile fichier(String nom, String contenu) {
        byte[] octets = contenu.getBytes(StandardCharsets.UTF_8);
        return new FauxFichier(nom, octets, octets.length);
    }

    /** Fichier de test : le serveur n'a besoin que du nom, de la taille et du contenu. */
    private record FauxFichier(String nom, byte[] contenu, long taille) implements MultipartFile {
        @Override public String getName() { return "fichier"; }
        @Override public String getOriginalFilename() { return nom; }
        @Override public String getContentType() { return "application/octet-stream"; }
        @Override public boolean isEmpty() { return taille == 0; }
        @Override public long getSize() { return taille; }
        @Override public byte[] getBytes() { return contenu; }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(contenu); }
        @Override public void transferTo(File destination) throws IOException { Files.write(destination.toPath(), contenu); }
    }
}
