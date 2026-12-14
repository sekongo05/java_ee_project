package com.entreprise.erp.achats.admin.utilisateur.controller;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.entreprise.erp.achats.admin.utilisateur.dto.UtilisateurDTO;
import com.entreprise.erp.achats.admin.utilisateur.entity.Service;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.utilisateur.service.UtilisateurService;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.service.SeuilConfigurationService;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
@ViewScoped
public class AdminController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private UtilisateurService utilisateurService;

    @EJB
    private SeuilConfigurationService seuilConfigurationService;

    @Inject
    private SessionController sessionController;

    private List<UtilisateurDTO> utilisateurs = new ArrayList<>();
    private List<Service> services = new ArrayList<>();
    private List<SeuilValidation> seuils = new ArrayList<>();
    private UtilisateurDTO utilisateurEnCours = nouveauFormulaireUtilisateur();
    private SeuilValidation seuilEnCours = new SeuilValidation();
    private String nomService;
    private Long serviceEnCoursId;
    private boolean modeModification;

    @jakarta.annotation.PostConstruct
    public void charger() {
        if (!estAdministrateur()) {
            return;
        }
        try {
            utilisateurs = utilisateurService.listerUtilisateurs(acteur());
            services = utilisateurService.listerServices(acteur());
            seuils = seuilConfigurationService.lister(acteur());
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void nouveauUtilisateur() {
        utilisateurEnCours = nouveauFormulaireUtilisateur();
        modeModification = false;
    }

    public void editerUtilisateur(UtilisateurDTO utilisateur) {
        utilisateurEnCours = new UtilisateurDTO();
        utilisateurEnCours.setId(utilisateur.getId());
        utilisateurEnCours.setNom(utilisateur.getNom());
        utilisateurEnCours.setEmail(utilisateur.getEmail());
        utilisateurEnCours.setRole(utilisateur.getRole());
        utilisateurEnCours.setActif(utilisateur.isActif());
        utilisateurEnCours.setServiceId(utilisateur.getServiceId());
        utilisateurEnCours.setServiceNom(utilisateur.getServiceNom());
        modeModification = true;
    }

    public void enregistrerUtilisateur() {
        try {
            utilisateurService.enregistrerUtilisateur(utilisateurEnCours, acteur());
            succes("Le compte utilisateur a été enregistré.");
            nouveauUtilisateur();
            utilisateurs = utilisateurService.listerUtilisateurs(acteur());
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void changerActivation(UtilisateurDTO utilisateur) {
        try {
            utilisateurService.changerActivation(utilisateur.getId(), !utilisateur.isActif(), acteur());
            succes(utilisateur.isActif() ? "Le compte a été désactivé." : "Le compte a été activé.");
            utilisateurs = utilisateurService.listerUtilisateurs(acteur());
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void ajouterService() {
        try {
            if (serviceEnCoursId == null) {
                utilisateurService.enregistrerService(nomService, acteur());
                succes("Le service a été créé.");
            } else {
                utilisateurService.modifierService(serviceEnCoursId, nomService, acteur());
                succes("Le service a été modifié.");
            }
            nomService = null;
            serviceEnCoursId = null;
            services = utilisateurService.listerServices(acteur());
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void editerService(Service service) {
        serviceEnCoursId = service.getId();
        nomService = service.getNom();
    }

    public void nouveauService() {
        serviceEnCoursId = null;
        nomService = null;
    }

    public void supprimerService(Service service) {
        try {
            utilisateurService.supprimerService(service.getId(), acteur());
            services = utilisateurService.listerServices(acteur());
            succes("Le service a été supprimé.");
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void nouveauSeuil() {
        seuilEnCours = new SeuilValidation();
    }

    public void editerSeuil(SeuilValidation seuil) {
        seuilEnCours = new SeuilValidation();
        seuilEnCours.setId(seuil.getId());
        seuilEnCours.setTypeDocument(seuil.getTypeDocument());
        seuilEnCours.setMontantMin(seuil.getMontantMin());
        seuilEnCours.setMontantMax(seuil.getMontantMax());
        seuilEnCours.setNiveau(seuil.getNiveau());
        seuilEnCours.setRoleRequis(seuil.getRoleRequis());
        seuilEnCours.setNbDevisMinimum(seuil.getNbDevisMinimum());
    }

    public void enregistrerSeuil() {
        try {
            seuilConfigurationService.enregistrer(seuilEnCours, acteur());
            nouveauSeuil();
            seuils = seuilConfigurationService.lister(acteur());
            succes("Le seuil de validation a été enregistré.");
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    public void supprimerSeuil(SeuilValidation seuil) {
        try {
            seuilConfigurationService.supprimer(seuil.getId(), acteur());
            seuils = seuilConfigurationService.lister(acteur());
            succes("Le seuil de validation a été supprimé.");
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    private UtilisateurDTO nouveauFormulaireUtilisateur() {
        UtilisateurDTO dto = new UtilisateurDTO();
        dto.setActif(true);
        return dto;
    }

    private Utilisateur acteur() {
        return sessionController == null ? null : sessionController.getUtilisateurConnecte();
    }

    private boolean estAdministrateur() {
        return sessionController != null && sessionController.hasRole(Role.ADMINISTRATEUR);
    }

    private void succes(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, message, null));
    }

    private void erreur(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }

    public List<UtilisateurDTO> getUtilisateurs() { return utilisateurs; }
    public List<Service> getServices() { return services; }
    public List<SeuilValidation> getSeuils() { return seuils; }
    public UtilisateurDTO getUtilisateurEnCours() { return utilisateurEnCours; }
    public void setUtilisateurEnCours(UtilisateurDTO utilisateurEnCours) { this.utilisateurEnCours = utilisateurEnCours; }
    public SeuilValidation getSeuilEnCours() { return seuilEnCours; }
    public void setSeuilEnCours(SeuilValidation seuilEnCours) { this.seuilEnCours = seuilEnCours; }
    public String getNomService() { return nomService; }
    public void setNomService(String nomService) { this.nomService = nomService; }
    public Long getServiceEnCoursId() { return serviceEnCoursId; }
    public boolean isModeModification() { return modeModification; }
    public Role[] getRoles() { return Role.values(); }
    public TypeDocument[] getTypesDocument() { return TypeDocument.values(); }
}
