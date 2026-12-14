package com.entreprise.erp.achats.achat.commande.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.entreprise.erp.achats.socle.entity.enums.StatutBC;

public class BonCommandeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String numero;
    private LocalDateTime dateCreation;
    private LocalDate dateLivraisonPrevue;
    private BigDecimal montantTotal = BigDecimal.ZERO;
    private StatutBC statut = StatutBC.BROUILLON;
    private Long devisId;
    private String devisNumero;
    private Long fournisseurId;
    private String fournisseurNom;
    private String creeParNom;
    private List<LigneCommandeDTO> lignes = new ArrayList<>();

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

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public LocalDate getDateLivraisonPrevue() {
        return dateLivraisonPrevue;
    }

    public void setDateLivraisonPrevue(LocalDate dateLivraisonPrevue) {
        this.dateLivraisonPrevue = dateLivraisonPrevue;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public StatutBC getStatut() {
        return statut;
    }

    public void setStatut(StatutBC statut) {
        this.statut = statut;
    }

    public Long getDevisId() {
        return devisId;
    }

    public void setDevisId(Long devisId) {
        this.devisId = devisId;
    }

    public String getDevisNumero() {
        return devisNumero;
    }

    public void setDevisNumero(String devisNumero) {
        this.devisNumero = devisNumero;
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

    public String getCreeParNom() {
        return creeParNom;
    }

    public void setCreeParNom(String creeParNom) {
        this.creeParNom = creeParNom;
    }

    public List<LigneCommandeDTO> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneCommandeDTO> lignes) {
        this.lignes = lignes;
    }
}
