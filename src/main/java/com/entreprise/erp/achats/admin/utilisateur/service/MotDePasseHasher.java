package com.entreprise.erp.achats.admin.utilisateur.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class MotDePasseHasher {

    private static final String ALGORITHME = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 600_000;
    private static final int TAILLE_SEL = 16;
    private static final int TAILLE_CLE = 256;
    private static final SecureRandom ALEA = new SecureRandom();

    public String hacher(String motDePasse) {
        if (motDePasse == null || motDePasse.isEmpty()) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire.");
        }
        byte[] sel = new byte[TAILLE_SEL];
        ALEA.nextBytes(sel);
        byte[] empreinte = calculer(motDePasse.toCharArray(), sel, ITERATIONS);
        return "pbkdf2-sha256$" + ITERATIONS + "$" + Base64.getEncoder().encodeToString(sel) + "$"
                + Base64.getEncoder().encodeToString(empreinte);
    }

    public boolean verifier(String motDePasse, String valeurStockee) {
        if (motDePasse == null || valeurStockee == null) {
            return false;
        }
        String[] parties = valeurStockee.split("\\$", -1);
        if (parties.length != 4 || !"pbkdf2-sha256".equals(parties[0])) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parties[1]);
            if (iterations < 100_000 || iterations > 2_000_000) {
                return false;
            }
            byte[] sel = Base64.getDecoder().decode(parties[2]);
            byte[] empreinteAttendue = Base64.getDecoder().decode(parties[3]);
            byte[] empreinteReelle = calculer(motDePasse.toCharArray(), sel, iterations);
            return MessageDigest.isEqual(empreinteAttendue, empreinteReelle);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private byte[] calculer(char[] motDePasse, byte[] sel, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(motDePasse, sel, iterations, TAILLE_CLE);
        try {
            return SecretKeyFactory.getInstance(ALGORITHME).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Le hachage sécurisé des mots de passe est indisponible.", e);
        } finally {
            spec.clearPassword();
            java.util.Arrays.fill(motDePasse, '\0');
        }
    }
}
