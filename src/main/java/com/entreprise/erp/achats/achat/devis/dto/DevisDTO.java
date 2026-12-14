package com.entreprise.erp.achats.achat.devis.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;

public class DevisDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String numero;
    private LocalDate dateValidite;
    private BigDecimal montantTotal = BigDecimal.ZERO;
    private boolean retenu;
    private StatutDevis statut = StatutDevis.RECU;
    private Long demandeAchatId;
    private String demandeNumero;
    private Long fournisseurId;
    private String fournisseurNom;
    private boolean moinsDisant;
    private List<LigneDevisDTO> lignes = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDate getDateValidite() {
        return dateValidite;
    }

    public void setDateValidite(LocalDate dateValidite) {
        this.dateValidite = dateValidite;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public boolean isRetenu() {
        return retenu;
    }

    public void setRetenu(boolean retenu) {
        this.retenu = retenu;
    }

    public StatutDevis getStatut() {
        return statut;
    }

    public void setStatut(StatutDevis statut) {
        this.statut = statut;
    }

    public Long getDemandeAchatId() {
        return demandeAchatId;
    }

    public void setDemandeAchatId(Long demandeAchatId) {
        this.demandeAchatId = demandeAchatId;
    }

    public String getDemandeNumero() {
        return demandeNumero;
    }

    public void setDemandeNumero(String demandeNumero) {
        this.demandeNumero = demandeNumero;
    }

    public Long getFournisseurId() {
        return fournisseurId;
    }

    public void setFournisseurId(Long fournisseurId) {
        this.fournisseurId = fournisseurId;
    }

    public String getFournisseurNom() {
        return fournisseurNom;
    }

    public void setFournisseurNom(String fournisseurNom) {
        this.fournisseurNom = fournisseurNom;
    }

    public boolean isMoinsDisant() {
        return moinsDisant;
    }

    public void setMoinsDisant(boolean moinsDisant) {
        this.moinsDisant = moinsDisant;
    }

    public List<LigneDevisDTO> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneDevisDTO> lignes) {
        this.lignes = lignes;
    }
}
