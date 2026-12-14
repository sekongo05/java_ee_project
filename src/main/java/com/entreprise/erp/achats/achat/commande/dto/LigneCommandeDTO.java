package com.entreprise.erp.achats.achat.commande.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class LigneCommandeDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final BigDecimal CENT = new BigDecimal("100");

    private Long id;
    private Long articleId;
    private String articleReference;
    private String articleDesignation;
    private int quantite;
    private BigDecimal prixUnitaire = BigDecimal.ZERO;
    private BigDecimal tva = BigDecimal.ZERO;

    public BigDecimal getSousTotalTTC() {
        if (prixUnitaire == null || quantite <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal ht = prixUnitaire.multiply(BigDecimal.valueOf(quantite));
        BigDecimal tauxTva = tva != null ? tva : BigDecimal.ZERO;
        BigDecimal coeff = BigDecimal.ONE.add(tauxTva.divide(CENT, 6, RoundingMode.HALF_UP));
        return ht.multiply(coeff).setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public String getArticleReference() {
        return articleReference;
    }

    public void setArticleReference(String articleReference) {
        this.articleReference = articleReference;
    }

    public String getArticleDesignation() {
        return articleDesignation;
    }

    public void setArticleDesignation(String articleDesignation) {
        this.articleDesignation = articleDesignation;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }

    public BigDecimal getTva() {
        return tva;
    }

    public void setTva(BigDecimal tva) {
        this.tva = tva;
    }
}
