package com.entreprise.erp.achats.socle.util;

/**
 * Types de documents numérotés séquentiellement par {@link NumeroGenerator}.
 * Chaque type porte son préfixe et la requête JPQL (constante, sans entrée utilisateur)
 * qui renvoie le plus grand numéro existant pour un préfixe annuel donné.
 */
public enum TypeNumero {

    DA("DA", "SELECT MAX(d.numero) FROM DemandeAchat d WHERE d.numero LIKE :prefixe"),
    BC("BC", "SELECT MAX(b.numero) FROM BonCommande b WHERE b.numero LIKE :prefixe"),
    REC("REC", "SELECT MAX(r.numero) FROM Reception r WHERE r.numero LIKE :prefixe");

    private final String prefixe;
    private final String requeteDernierNumero;

    TypeNumero(String prefixe, String requeteDernierNumero) {
        this.prefixe = prefixe;
        this.requeteDernierNumero = requeteDernierNumero;
    }

    public String getPrefixe() {
        return prefixe;
    }

    String getRequeteDernierNumero() {
        return requeteDernierNumero;
    }
}
