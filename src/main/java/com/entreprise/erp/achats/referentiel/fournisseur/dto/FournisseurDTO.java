package com.entreprise.erp.achats.referentiel.fournisseur.dto;

import java.io.Serializable;

import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;

public class FournisseurDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String raisonSociale;
    private String email;
    private String telephone;
    private StatutFournisseur statut;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRaisonSociale() {
        return raisonSociale;
    }

    public void setRaisonSociale(String raisonSociale) {
        this.raisonSociale = raisonSociale;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public StatutFournisseur getStatut() {
        return statut;
    }

    public void setStatut(StatutFournisseur statut) {
        this.statut = statut;
    }
}
