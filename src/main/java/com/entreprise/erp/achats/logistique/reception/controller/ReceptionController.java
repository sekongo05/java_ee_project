package com.entreprise.erp.achats.logistique.reception.controller;

import java.io.Serializable;
import java.util.List;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.logistique.reception.dto.ReceptionDTO;
import com.entreprise.erp.achats.logistique.reception.service.ReceptionService;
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
public class ReceptionController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private ReceptionService service;

    @Inject
    private SessionController sessionController;

    private List<ReceptionDTO> receptions;
    private List<BonCommande> commandes;
    private ReceptionDTO reception;
    private Long commandeChoisieId;

    @PostConstruct
    public void init() {
        charger();
    }

    private void charger() {
        receptions = service.lister();
        commandes = service.commandesAReceptionner();
    }

    /** Ouvre la fenêtre de saisie à vide. */
    public void nouvelle() {
        reception = null;
        commandeChoisieId = null;
    }

    /** Appelée quand on choisit une commande : pré-remplit les lignes. */
    public void choisirCommande() {
        if (commandeChoisieId == null) {
            reception = null;
            return;
        }
        try {
            reception = service.preparer(commandeChoisieId);
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void enregistrer() {
        try {
            service.enregistrer(reception, sessionController.getUtilisateurConnecte());
            info("Réception enregistrée.");
            reception = null;
            commandeChoisieId = null;
            charger();
        } catch (MetierException e) {
            erreur(e.getMessage());
            FacesContext.getCurrentInstance().validationFailed(); // garde la fenêtre ouverte
        }
    }

    private void info(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, message, null));
    }

    private void erreur(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }

    // Getters / setters
    public List<ReceptionDTO> getReceptions() { return receptions; }
    public List<BonCommande> getCommandes() { return commandes; }
    public ReceptionDTO getReception() { return reception; }
    public void setReception(ReceptionDTO reception) { this.reception = reception; }
    public Long getCommandeChoisieId() { return commandeChoisieId; }
    public void setCommandeChoisieId(Long id) { this.commandeChoisieId = id; }
}
