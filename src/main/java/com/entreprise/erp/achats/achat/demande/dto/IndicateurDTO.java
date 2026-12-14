package com.entreprise.erp.achats.achat.demande.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/** Carte d'indicateur affichée sur le tableau de bord (F11). */
public class IndicateurDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Couleur de la carte : neutre, à traiter, positif, alerte. */
    public enum Niveau { INFO, A_TRAITER, SUCCES, ALERTE }

    private final String libelle;
    private final BigDecimal valeur;
    private final boolean monetaire;
    private final Niveau niveau;
    private final String lien;

    private IndicateurDTO(String libelle, BigDecimal valeur, boolean monetaire, Niveau niveau, String lien) {
        this.libelle = libelle;
        this.valeur = valeur == null ? BigDecimal.ZERO : valeur;
        this.monetaire = monetaire;
        this.niveau = niveau;
        this.lien = lien;
    }

    public static IndicateurDTO compteur(String libelle, long valeur, Niveau niveau, String lien) {
        return new IndicateurDTO(libelle, BigDecimal.valueOf(valeur), false, niveau, lien);
    }

    public static IndicateurDTO montant(String libelle, BigDecimal valeur, Niveau niveau, String lien) {
        return new IndicateurDTO(libelle, valeur, true, niveau, lien);
    }

    public String getLibelle() {
        return libelle;
    }

    public BigDecimal getValeur() {
        return valeur;
    }

    public boolean isMonetaire() {
        return monetaire;
    }

    public Niveau getNiveau() {
        return niveau;
    }

    public String getLien() {
        return lien;
    }

    /** Classe CSS de la carte, dérivée du niveau. */
    public String getStyleClass() {
        return "kpi-" + niveau.name().toLowerCase().replace('_', '-');
    }
}
