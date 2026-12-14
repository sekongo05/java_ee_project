package com.entreprise.erp.achats.socle.util;

import java.time.LocalDate;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Génère les numéros séquentiels annuels des documents : {@code DA-2026-0001}, {@code BC-2026-0001},
 * {@code REC-2026-0001}. La séquence repart à 1 chaque année.
 * <p>
 * Doit être appelé depuis un EJB transactionnel ; la contrainte d'unicité sur {@code numero}
 * garantit qu'aucun doublon ne peut être enregistré en cas de création simultanée.
 */
@ApplicationScoped
public class NumeroGenerator {

    private static final String SEPARATEUR = "-";

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public String generer(TypeNumero type) {
        int annee = LocalDate.now().getYear();
        String prefixeAnnuel = type.getPrefixe() + SEPARATEUR + annee + SEPARATEUR;
        String dernierNumero = em.createQuery(type.getRequeteDernierNumero(), String.class)
                .setParameter("prefixe", prefixeAnnuel + "%")
                .getSingleResult();
        return formater(type, annee, prochaineSequence(dernierNumero));
    }

    static String formater(TypeNumero type, int annee, long sequence) {
        return String.format("%s%s%d%s%04d", type.getPrefixe(), SEPARATEUR, annee, SEPARATEUR, sequence);
    }

    static long prochaineSequence(String dernierNumero) {
        if (dernierNumero == null || dernierNumero.isBlank()) {
            return 1L;
        }
        String sequence = dernierNumero.substring(dernierNumero.lastIndexOf(SEPARATEUR) + 1);
        return Long.parseLong(sequence) + 1;
    }
}
