package com.entreprise.erp.achats.achat.demande.dto;

import java.io.Serializable;
import java.math.BigDecimal;

public class LigneDemandeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long articleId;
    private String articleReference;
    private String articleDesignation;
    private String articleUnite;
    private int quantite;
    private BigDecimal prixEstime = BigDecimal.ZERO;
    private String observation;

    /** Montant estimé de la ligne (quantité × prix estimé), en FCFA. */
    public BigDecimal getMontantLigne() {
        if (prixEstime == null) {
            return BigDecimal.ZERO;
        }
        return prixEstime.multiply(BigDecimal.valueOf(quantite));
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

    public String getArticleUnite() {
        return articleUnite;
    }

    public void setArticleUnite(String articleUnite) {
        this.articleUnite = articleUnite;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixEstime() {
        return prixEstime;
    }

    public void setPrixEstime(BigDecimal prixEstime) {
        this.prixEstime = prixEstime;
    }

    public String getObservation() {
        return observation;
    }

    public void setObservation(String observation) {
        this.observation = observation;
    }
}
