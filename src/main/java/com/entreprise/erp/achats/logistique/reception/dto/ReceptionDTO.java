package com.entreprise.erp.achats.logistique.reception.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReceptionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String numero;
    private LocalDate dateReception = LocalDate.now();
    private Long commandeId;
    private String commandeNumero;
    private String statut;            // TOTALE / PARTIELLE
    private String commentaire;
    private List<LigneDTO> lignes = new ArrayList<>();

    public static class LigneDTO implements Serializable {
        private static final long serialVersionUID = 1L;

        private Long ligneCommandeId;
        private String article;
        private BigDecimal quantiteCommandee = BigDecimal.ZERO;
        private BigDecimal quantiteDejaRecue = BigDecimal.ZERO;
        private BigDecimal quantiteRecue = BigDecimal.ZERO;   // saisie

        public Long getLigneCommandeId() { return ligneCommandeId; }
        public void setLigneCommandeId(Long v) { this.ligneCommandeId = v; }
        public String getArticle() { return article; }
        public void setArticle(String v) { this.article = v; }
        public BigDecimal getQuantiteCommandee() { return quantiteCommandee; }
        public void setQuantiteCommandee(BigDecimal v) { this.quantiteCommandee = v; }
        public BigDecimal getQuantiteDejaRecue() { return quantiteDejaRecue; }
        public void setQuantiteDejaRecue(BigDecimal v) { this.quantiteDejaRecue = v; }
        public BigDecimal getQuantiteRecue() { return quantiteRecue; }
        public void setQuantiteRecue(BigDecimal v) { this.quantiteRecue = v; }
        public BigDecimal getResteARecevoir() {
            BigDecimal commandee = quantiteCommandee == null ? BigDecimal.ZERO : quantiteCommandee;
            BigDecimal dejaRecue = quantiteDejaRecue == null ? BigDecimal.ZERO : quantiteDejaRecue;
            return commandee.subtract(dejaRecue);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public LocalDate getDateReception() { return dateReception; }
    public void setDateReception(LocalDate d) { this.dateReception = d; }
    public Long getCommandeId() { return commandeId; }
    public void setCommandeId(Long id) { this.commandeId = id; }
    public String getCommandeNumero() { return commandeNumero; }
    public void setCommandeNumero(String n) { this.commandeNumero = n; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String c) { this.commentaire = c; }
    public List<LigneDTO> getLignes() { return lignes; }
    public void setLignes(List<LigneDTO> lignes) { this.lignes = lignes; }
}
