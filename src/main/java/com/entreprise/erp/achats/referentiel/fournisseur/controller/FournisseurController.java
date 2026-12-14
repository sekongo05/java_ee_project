package com.entreprise.erp.achats.referentiel.fournisseur.controller;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.referentiel.fournisseur.dto.FournisseurDTO;
import com.entreprise.erp.achats.referentiel.fournisseur.service.FournisseurService;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
@ViewScoped
public class FournisseurController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private FournisseurService fournisseurService;

    @Inject
    private SessionController sessionController;

    private List<FournisseurDTO> fournisseurs = new ArrayList<>();
    private FournisseurDTO fournisseurEnCours = nouveauFormulaire();
    private String termeRecherche;

    @PostConstruct
    public void initialiser() {
        if (sessionController != null && sessionController.peutGererReferentiel()) {
            rechercher();
        }
    }

    public void rechercher() {
        fournisseurs = fournisseurService.rechercher(termeRecherche);
    }

    public void nouveau() {
        fournisseurEnCours = nouveauFormulaire();
    }

    public void editer(FournisseurDTO fournisseur) {
        FournisseurDTO copie = new FournisseurDTO();
        copie.setId(fournisseur.getId());
        copie.setRaisonSociale(fournisseur.getRaisonSociale());
        copie.setEmail(fournisseur.getEmail());
        copie.setTelephone(fournisseur.getTelephone());
        copie.setStatut(fournisseur.getStatut());
        fournisseurEnCours = copie;
    }

    public void enregistrer() {
        try {
            fournisseurService.enregistrer(fournisseurEnCours, utilisateurConnecte());
            fournisseurEnCours = nouveauFormulaire();
            rechercher();
            message(FacesMessage.SEVERITY_INFO, "Le fournisseur a été enregistré.");
        } catch (MetierException e) {
            message(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public void changerStatut(FournisseurDTO fournisseur, StatutFournisseur statut) {
        try {
            fournisseurService.changerStatut(fournisseur.getId(), statut, utilisateurConnecte());
            rechercher();
            message(FacesMessage.SEVERITY_INFO, "Le statut du fournisseur a été mis à jour.");
        } catch (MetierException e) {
            message(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    private FournisseurDTO nouveauFormulaire() {
        FournisseurDTO dto = new FournisseurDTO();
        dto.setStatut(StatutFournisseur.ACTIF);
        return dto;
    }

    private Utilisateur utilisateurConnecte() {
        return sessionController == null ? null : sessionController.getUtilisateurConnecte();
    }

    private void message(FacesMessage.Severity severite, String texte) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severite, texte, null));
    }

    public List<FournisseurDTO> getFournisseurs() { return fournisseurs; }
    public FournisseurDTO getFournisseurEnCours() { return fournisseurEnCours; }
    public void setFournisseurEnCours(FournisseurDTO fournisseurEnCours) { this.fournisseurEnCours = fournisseurEnCours; }
    public String getTermeRecherche() { return termeRecherche; }
    public void setTermeRecherche(String termeRecherche) { this.termeRecherche = termeRecherche; }
    public StatutFournisseur[] getStatuts() { return StatutFournisseur.values(); }
}
