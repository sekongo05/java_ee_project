package com.entreprise.erp.achats.achat.devis.controller;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.devis.dto.DevisDTO;
import com.entreprise.erp.achats.achat.devis.dto.LigneDevisDTO;
import com.entreprise.erp.achats.achat.devis.service.DevisService;
import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.socle.config.MetierException;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
@ViewScoped
public class DevisController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private DevisService devisService;

    @Inject
    private SessionController sessionController;

    private List<DemandeAchat> demandesValidees;
    private List<Fournisseur> fournisseursActifs;
    private List<Article> articles;
    private List<DevisDTO> devisComparatif;

    private Long demandeSelectionneeId;
    private int quotaMinimum = 1;

    private DevisDTO nouveauDevis = new DevisDTO();
    private LigneDevisDTO nouvelleLigne = new LigneDevisDTO();

    @PostConstruct
    public void init() {
        demandesValidees = devisService.listerDemandesValidees();
        fournisseursActifs = devisService.listerFournisseursActifs();
        articles = devisService.listerArticles();
        if (!demandesValidees.isEmpty()) {
            demandeSelectionneeId = demandesValidees.get(0).getId();
            chargerComparatif();
        }
    }

    public void chargerComparatif() {
        devisComparatif = devisService.comparerParDemande(demandeSelectionneeId);
        quotaMinimum = devisService.getQuotaMinimumPourDemande(demandeSelectionneeId);
        nouveauDevis.setDemandeAchatId(demandeSelectionneeId);
    }

    public void ajouterLigne() {
        if (nouvelleLigne.getArticleId() == null) {
            ajouterMessage(FacesMessage.SEVERITY_WARN, "Sélectionnez un article.");
            return;
        }
        articles.stream()
                .filter(a -> a.getId().equals(nouvelleLigne.getArticleId()))
                .findFirst()
                .ifPresent(a -> {
                    nouvelleLigne.setArticleReference(a.getReference());
                    nouvelleLigne.setArticleDesignation(a.getDesignation());
                });
        nouveauDevis.getLignes().add(nouvelleLigne);
        nouvelleLigne = new LigneDevisDTO();
    }

    public void supprimerLigne(int index) {
        if (index >= 0 && index < nouveauDevis.getLignes().size()) {
            nouveauDevis.getLignes().remove(index);
        }
    }

    public void enregistrerDevis() {
        try {
            nouveauDevis.setDemandeAchatId(demandeSelectionneeId);
            devisService.enregistrerDevis(nouveauDevis, sessionController.getUtilisateurConnecte());
            nouveauDevis = new DevisDTO();
            nouveauDevis.setDemandeAchatId(demandeSelectionneeId);
            chargerComparatif();
            ajouterMessage(FacesMessage.SEVERITY_INFO, "Devis enregistré avec succès.");
        } catch (MetierException e) {
            ajouterMessage(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public void retenirDevis(Long devisId) {
        try {
            devisService.selectionnerDevisRetenu(devisId, sessionController.getUtilisateurConnecte());
            chargerComparatif();
            ajouterMessage(FacesMessage.SEVERITY_INFO, "Devis retenu avec succès.");
        } catch (MetierException e) {
            ajouterMessage(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public BigDecimal getTotalNouveauDevis() {
        return nouveauDevis.getLignes().stream()
                .map(LigneDevisDTO::getSousTotalTTC)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void ajouterMessage(FacesMessage.Severity severity, String detail) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, detail, null));
    }

    public List<DemandeAchat> getDemandesValidees() {
        return demandesValidees;
    }

    public List<Fournisseur> getFournisseursActifs() {
        return fournisseursActifs;
    }

    public List<Article> getArticles() {
        return articles;
    }

    public List<DevisDTO> getDevisComparatif() {
        return devisComparatif;
    }

    public Long getDemandeSelectionneeId() {
        return demandeSelectionneeId;
    }

    public void setDemandeSelectionneeId(Long demandeSelectionneeId) {
        this.demandeSelectionneeId = demandeSelectionneeId;
    }

    public int getQuotaMinimum() {
        return quotaMinimum;
    }

    public DevisDTO getNouveauDevis() {
        return nouveauDevis;
    }

    public LigneDevisDTO getNouvelleLigne() {
        return nouvelleLigne;
    }
}
