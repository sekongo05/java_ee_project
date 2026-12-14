package com.entreprise.erp.achats.admin.utilisateur.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MotDePasseHasherTest {

    private final MotDePasseHasher hasher = new MotDePasseHasher();

    @Test
    void stockeUnHachageSaleEtVerifieLeMotDePasse() {
        String premierHachage = hasher.hacher("mot-de-passe-solide");
        String secondHachage = hasher.hacher("mot-de-passe-solide");

        assertNotEquals("mot-de-passe-solide", premierHachage);
        assertNotEquals(premierHachage, secondHachage);
        assertTrue(hasher.verifier("mot-de-passe-solide", premierHachage));
        assertFalse(hasher.verifier("mauvais-mot-de-passe", premierHachage));
    }
}
