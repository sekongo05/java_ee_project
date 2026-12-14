package com.entreprise.erp.achats.finance.facture.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class FactureDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String numeroFacture;
    private LocalDate dateFacture = LocalDate.now();
    private Long commandeId;
    private String commandeNumero;
    private String fournisseurNom;
    private BigDecimal montantHT;
    private BigDecimal montantTVA = BigDecimal.ZERO;
    private BigDecimal montantTTC;
    private BigDecimal montantCommande;
    private BigDecimal montantRecu;
    private BigDecimal ecartMontant;
    private String statutRapprochement;   // NON_RAPPROCHEE / CONFORME / ECART
    private String motifEcart;
    private String statut;                // SAISIE / PAYEE
    private LocalDateTime dateReglement;
    private String modeReglement;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getNumeroFacture() { return numeroFacture; }
    public void setNumeroFacture(String v) { this.numeroFacture = v; }
    public LocalDate getDateFacture() { return dateFacture; }
    public void setDateFacture(LocalDate v) { this.dateFacture = v; }
    public Long getCommandeId() { return commandeId; }
    public void setCommandeId(Long v) { this.commandeId = v; }
    public String getCommandeNumero() { return commandeNumero; }
    public void setCommandeNumero(String v) { this.commandeNumero = v; }
    public String getFournisseurNom() { return fournisseurNom; }
    public void setFournisseurNom(String v) { this.fournisseurNom = v; }
    public BigDecimal getMontantHT() { return montantHT; }
    public void setMontantHT(BigDecimal v) { this.montantHT = v; }
    public BigDecimal getMontantTVA() { return montantTVA; }
    public void setMontantTVA(BigDecimal v) { this.montantTVA = v; }
    public BigDecimal getMontantTTC() { return montantTTC; }
    public void setMontantTTC(BigDecimal v) { this.montantTTC = v; }
    public BigDecimal getMontantCommande() { return montantCommande; }
    public void setMontantCommande(BigDecimal v) { this.montantCommande = v; }
    public BigDecimal getMontantRecu() { return montantRecu; }
    public void setMontantRecu(BigDecimal v) { this.montantRecu = v; }
    public BigDecimal getEcartMontant() { return ecartMontant; }
    public void setEcartMontant(BigDecimal v) { this.ecartMontant = v; }
    public String getStatutRapprochement() { return statutRapprochement; }
    public void setStatutRapprochement(String v) { this.statutRapprochement = v; }
    public String getMotifEcart() { return motifEcart; }
    public void setMotifEcart(String v) { this.motifEcart = v; }
    public String getStatut() { return statut; }
    public void setStatut(String v) { this.statut = v; }
    public LocalDateTime getDateReglement() { return dateReglement; }
    public void setDateReglement(LocalDateTime v) { this.dateReglement = v; }
    public String getModeReglement() { return modeReglement; }
    public void setModeReglement(String v) { this.modeReglement = v; }
}