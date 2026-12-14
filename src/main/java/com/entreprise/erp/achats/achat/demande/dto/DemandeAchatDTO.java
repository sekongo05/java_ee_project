package com.entreprise.erp.achats.achat.demande.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.entreprise.erp.achats.socle.entity.enums.StatutDA;

public class DemandeAchatDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String numero;
    private LocalDateTime dateCreation;
    private BigDecimal montantTotal = BigDecimal.ZERO;
    private String motif;
    private StatutDA statut = StatutDA.BROUILLON;
    private Long createurId;
    private String createurNom;
    private Long version;
    private List<LigneDemandeDTO> lignes = new ArrayList<>();

    public boolean isBrouillon() {
        return statut == StatutDA.BROUILLON;
    }

    /** Libellé lisible du statut, affiché dans le tampon. */
    public String getStatutLibelle() {
        if (statut == null) {
            return "";
        }
        return switch (statut) {
            case BROUILLON -> "Brouillon";
            case SOUMISE -> "Soumise";
            case EN_VALIDATION -> "En validation";
            case VALIDEE -> "Validée";
            case REJETEE -> "Rejetée";
            case EN_COMMANDE -> "En commande";
            case CLOTUREE -> "Clôturée";
        };
    }

    /** Encre du tampon (severity PrimeFaces de p:tag). Brouillon : encre neutre. */
    public String getStatutSeverite() {
        if (statut == null) {
            return null;
        }
        return switch (statut) {
            case BROUILLON -> null;
            case SOUMISE, EN_VALIDATION -> "warning";
            case VALIDEE, EN_COMMANDE, CLOTUREE -> "success";
            case REJETEE -> "danger";
        };
    }

    public boolean isNouvelle() {
        return id == null;
    }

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

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public StatutDA getStatut() {
        return statut;
    }

    public void setStatut(StatutDA statut) {
        this.statut = statut;
    }

    public Long getCreateurId() {
        return createurId;
    }

    public void setCreateurId(Long createurId) {
        this.createurId = createurId;
    }

    public String getCreateurNom() {
        return createurNom;
    }

    public void setCreateurNom(String createurNom) {
        this.createurNom = createurNom;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public List<LigneDemandeDTO> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneDemandeDTO> lignes) {
        this.lignes = lignes;
    }
}
