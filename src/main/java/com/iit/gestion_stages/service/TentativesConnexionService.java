package com.iit.gestion_stages.service;

import com.iit.gestion_stages.exception.TropDeTentativesException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TentativesConnexionService {

    private static final int MAX_ECHECS = 5;
    private static final Duration BLOCAGE = Duration.ofMinutes(15);

    private record Etat(int echecs, Instant dernierEchec) {}

    private final Map<String, Etat> etats = new ConcurrentHashMap<>();

    public void verifier(String email) {
        String cle = cle(email);
        Etat etat = etats.get(cle);
        if (etat == null) {
            return;
        }
        if (etat.dernierEchec().plus(BLOCAGE).isBefore(Instant.now())) {
            etats.remove(cle);
            return;
        }
        if (etat.echecs() >= MAX_ECHECS) {
            throw new TropDeTentativesException("Trop de tentatives échouées. Réessayez dans quelques minutes");
        }
    }

    public void enregistrerEchec(String email) {
        etats.merge(cle(email), new Etat(1, Instant.now()),
                (ancien, nouveau) -> new Etat(ancien.echecs() + 1, nouveau.dernierEchec()));
    }

    public void enregistrerSucces(String email) {
        etats.remove(cle(email));
    }

    private String cle(String email) {
        return email.trim().toLowerCase();
    }
}