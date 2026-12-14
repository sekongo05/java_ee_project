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

    /** Icône PrimeIcons de la carte, déduite du module vers lequel elle mène. */
    public String getIcone() {
        if (lien == null) {
            return "pi pi-chart-bar";
        }
        if (lien.contains("a-valider")) {
            return "pi pi-check-square";
        }
        if (lien.contains("devis")) {
            return "pi pi-sliders-h";
        }
        if (lien.contains("commandes")) {
            return "pi pi-shopping-cart";
        }
        if (lien.contains("receptions")) {
            return "pi pi-truck";
        }
        if (lien.contains("factures")) {
            return "pi pi-wallet";
        }
        if (lien.contains("fournisseurs")) {
            return "pi pi-building";
        }
        if (lien.contains("utilisateurs")) {
            return "pi pi-users";
        }
        return "pi pi-file-edit";
    }

    /**
     * Classe CSS de la carte, dérivée du niveau. Un indicateur à zéro reste neutre :
     * la couleur d'urgence n'apparaît que s'il y a réellement quelque chose à voir.
     */
    public String getStyleClass() {
        if (valeur.signum() == 0) {
            return "kpi-calme";
        }
        return "kpi-" + niveau.name().toLowerCase().replace('_', '-');
    }
}
