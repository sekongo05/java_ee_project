package com.entreprise.erp.achats.achat.demande.controller;

import java.io.Serializable;
import java.util.List;

import com.entreprise.erp.achats.achat.demande.dto.DemandeAchatDTO;
import com.entreprise.erp.achats.achat.demande.dto.IndicateurDTO;
import com.entreprise.erp.achats.achat.demande.service.DashboardService;
import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.socle.config.MetierException;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/** F11 — Tableau de bord : indicateurs selon le rôle + dernières DA de l'utilisateur. */
@Named
@ViewScoped
public class DashboardController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private DashboardService dashboardService;

    @Inject
    private SessionController sessionController;

    private List<IndicateurDTO> indicateurs = List.of();
    private List<DemandeAchatDTO> dernieresDemandes = List.of();
    private List<IndicateurDTO> pipeline = List.of();

    @PostConstruct
    public void init() {
        Utilisateur utilisateur = sessionController.getUtilisateurConnecte();
        try {
            indicateurs = dashboardService.indicateursPour(utilisateur);
            dernieresDemandes = dashboardService.dernieresDemandesDe(utilisateur);
            pipeline = dashboardService.pipeline(utilisateur);
        } catch (MetierException e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), ""));
        }
    }

    public List<IndicateurDTO> getIndicateurs() {
        return indicateurs;
    }

    public List<IndicateurDTO> getPipeline() {
        return pipeline;
    }

    public List<DemandeAchatDTO> getDernieresDemandes() {
        return dernieresDemandes;
    }
}
