package com.entreprise.erp.achats.finance.facture.controller;

import java.io.Serializable;
import java.util.List;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.finance.facture.dto.FactureDTO;
import com.entreprise.erp.achats.finance.facture.service.FactureService;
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
public class FactureController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB private FactureService service;
    @Inject private SessionController sessionController;

    private List<FactureDTO> factures;
    private List<BonCommande> commandes;
    private FactureDTO facture = new FactureDTO();

    @PostConstruct
    public void init() { charger(); }

    private void charger() {
        factures = service.lister();
        commandes = service.commandesFacturables();
    }

    public void nouvelle() { facture = new FactureDTO(); }

    public void enregistrer() {
        try {
            service.saisir(facture, utilisateur());
            info("Facture enregistrée.");
            facture = new FactureDTO();
            charger();
        } catch (MetierException e) {
            erreur(e.getMessage());
            FacesContext.getCurrentInstance().validationFailed();
        }
    }

    public void rapprocher(FactureDTO f) {
        try {
            FactureDTO r = service.rapprocher(f.getId(), utilisateur());
            if ("CONFORME".equals(r.getStatutRapprochement())) {
                info("Facture conforme (commande " + r.getMontantCommande()
                        + " / reçu " + r.getMontantRecu() + ").");
            } else {
                erreur("Écart de " + r.getEcartMontant() + " détecté (commande "
                        + r.getMontantCommande() + " / reçu " + r.getMontantRecu() + ").");
            }
            charger();
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void preparerReglement(FactureDTO f) { facture = f; }

    public void regler() {
        try {
            service.regler(facture.getId(), facture.getMotifEcart(), facture.getModeReglement(), utilisateur());
            info("Règlement enregistré.");
            facture = new FactureDTO();
            charger();
        } catch (MetierException e) {
            erreur(e.getMessage());
            FacesContext.getCurrentInstance().validationFailed();
        }
    }

    private Utilisateur utilisateur() {
        return sessionController.getUtilisateurConnecte();
    }

    private void info(String m) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, m, null));
    }
    private void erreur(String m) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, m, null));
    }

    public List<FactureDTO> getFactures() { return factures; }
    public List<BonCommande> getCommandes() { return commandes; }
    public FactureDTO getFacture() { return facture; }
    public void setFacture(FactureDTO facture) { this.facture = facture; }
}
