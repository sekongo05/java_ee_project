package com.entreprise.erp.achats.achat.commande.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

import com.entreprise.erp.achats.achat.commande.dto.BonCommandeDTO;
import com.entreprise.erp.achats.achat.commande.service.CommandeService;
import com.entreprise.erp.achats.achat.devis.dto.DevisDTO;
import com.entreprise.erp.achats.achat.devis.service.DevisService;
import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.socle.config.MetierException;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
@ViewScoped
public class CommandeController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private CommandeService commandeService;

    @EJB
    private DevisService devisService;

    @Inject
    private SessionController sessionController;

    private List<BonCommandeDTO> commandes;
    private List<DevisDTO> devisRetenus;
    private BonCommandeDTO commandeSelectionnee;

    private Long devisSelectionneId;
    private LocalDate dateLivraisonPrevue;
    private Long commandeIdParam;

    @PostConstruct
    public void init() {
        recharger();
    }

    public void recharger() {
        commandes = commandeService.listerTous();
        devisRetenus = devisService.listerRetenus();
    }

    public void chargerDetail() {
        if (commandeIdParam == null) {
            return;
        }
        try {
            commandeSelectionnee = commandeService.trouverParId(commandeIdParam);
        } catch (MetierException e) {
            ajouterMessage(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public void genererBonCommande() {
        try {
            commandeService.genererDepuisDevis(devisSelectionneId, dateLivraisonPrevue,
                    sessionController.getUtilisateurConnecte());
            devisSelectionneId = null;
            dateLivraisonPrevue = null;
            recharger();
            ajouterMessage(FacesMessage.SEVERITY_INFO, "Bon de commande généré en brouillon.");
        } catch (MetierException e) {
            ajouterMessage(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public void soumettre(Long bcId) {
        try {
            commandeService.soumettre(bcId, sessionController.getUtilisateurConnecte());
            recharger();
            if (commandeSelectionnee != null && commandeSelectionnee.getId().equals(bcId)) {
                commandeSelectionnee = commandeService.trouverParId(bcId);
            }
            ajouterMessage(FacesMessage.SEVERITY_INFO, "Bon de commande soumis à validation.");
        } catch (MetierException e) {
            ajouterMessage(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public void envoyerFournisseur(Long bcId) {
        try {
            commandeService.envoyerFournisseur(bcId, sessionController.getUtilisateurConnecte());
            recharger();
            if (commandeSelectionnee != null && commandeSelectionnee.getId().equals(bcId)) {
                commandeSelectionnee = commandeService.trouverParId(bcId);
            }
            ajouterMessage(FacesMessage.SEVERITY_INFO, "Bon de commande envoyé au fournisseur.");
        } catch (MetierException e) {
            ajouterMessage(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public void telechargerPdf(Long bcId) {
        FacesContext facesContext = FacesContext.getCurrentInstance();
        try {
            byte[] pdf = commandeService.exporterPdf(bcId);
            BonCommandeDTO dto = commandeService.trouverParId(bcId);

            ExternalContext externalContext = facesContext.getExternalContext();
            externalContext.responseReset();
            externalContext.setResponseContentType("application/pdf");
            externalContext.setResponseHeader("Content-Disposition",
                    "attachment; filename=\"" + dto.getNumero() + ".pdf\"");
            externalContext.setResponseContentLength(pdf.length);

            try (OutputStream out = externalContext.getResponseOutputStream()) {
                out.write(pdf);
                out.flush();
            }
            facesContext.responseComplete();
        } catch (MetierException | IOException e) {
            ajouterMessage(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    private void ajouterMessage(FacesMessage.Severity severity, String detail) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, detail, null));
    }

    public List<BonCommandeDTO> getCommandes() {
        return commandes;
    }

    public List<DevisDTO> getDevisRetenus() {
        return devisRetenus;
    }

    public BonCommandeDTO getCommandeSelectionnee() {
        return commandeSelectionnee;
    }

    public Long getDevisSelectionneId() {
        return devisSelectionneId;
    }

    public void setDevisSelectionneId(Long devisSelectionneId) {
        this.devisSelectionneId = devisSelectionneId;
    }

    public LocalDate getDateLivraisonPrevue() {
        return dateLivraisonPrevue;
    }

    public void setDateLivraisonPrevue(LocalDate dateLivraisonPrevue) {
        this.dateLivraisonPrevue = dateLivraisonPrevue;
    }

    public Long getCommandeIdParam() {
        return commandeIdParam;
    }

    public void setCommandeIdParam(Long commandeIdParam) {
        this.commandeIdParam = commandeIdParam;
    }
}
