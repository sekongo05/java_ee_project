package com.entreprise.erp.achats.referentiel.article.dto;

import java.io.Serializable;
import java.math.BigDecimal;

public class ArticleDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String reference;
    private String designation;
    private String unite;
    private BigDecimal prixIndicatif;

    public ArticleDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getUnite() {
        return unite;
    }

    public void setUnite(String unite) {
        this.unite = unite;
    }

    public BigDecimal getPrixIndicatif() {
        return prixIndicatif;
    }

    public void setPrixIndicatif(BigDecimal prixIndicatif) {
        this.prixIndicatif = prixIndicatif;
    }
}
