package com.entreprise.erp.achats.referentiel.article.controller;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.referentiel.article.dto.ArticleDTO;
import com.entreprise.erp.achats.referentiel.article.service.ArticleService;
import com.entreprise.erp.achats.socle.config.MetierException;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
@ViewScoped
public class ArticleController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private ArticleService articleService;

    @Inject
    private SessionController sessionController;

    private List<ArticleDTO> articles = new ArrayList<>();
    private ArticleDTO articleEnCours = new ArticleDTO();
    private String termeRecherche;

    @PostConstruct
    public void initialiser() {
        if (sessionController != null && sessionController.peutGererReferentiel()) {
            charger();
        }
    }

    public void charger() {
        articles = articleService.lister();
    }

    public void rechercher() {
        articles = articleService.rechercher(termeRecherche);
    }

    public void nouveau() {
        articleEnCours = new ArticleDTO();
    }

    public void editer(ArticleDTO article) {
        ArticleDTO copie = new ArticleDTO();
        copie.setId(article.getId());
        copie.setReference(article.getReference());
        copie.setDesignation(article.getDesignation());
        copie.setUnite(article.getUnite());
        copie.setPrixIndicatif(article.getPrixIndicatif());
        articleEnCours = copie;
    }

    public void enregistrer() {
        try {
            articleService.enregistrer(articleEnCours, utilisateurConnecte());
            articleEnCours = new ArticleDTO();
            rechercher();
            message(FacesMessage.SEVERITY_INFO, "L'article a été enregistré.");
        } catch (MetierException e) {
            message(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    public void supprimer(ArticleDTO article) {
        try {
            articleService.supprimer(article.getId(), utilisateurConnecte());
            rechercher();
            message(FacesMessage.SEVERITY_INFO, "L'article a été supprimé.");
        } catch (MetierException e) {
            message(FacesMessage.SEVERITY_ERROR, e.getMessage());
        }
    }

    private Utilisateur utilisateurConnecte() {
        return sessionController == null ? null : sessionController.getUtilisateurConnecte();
    }

    private void message(FacesMessage.Severity severite, String texte) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severite, texte, null));
    }

    public List<ArticleDTO> getArticles() { return articles; }
    public ArticleDTO getArticleEnCours() { return articleEnCours; }
    public void setArticleEnCours(ArticleDTO articleEnCours) { this.articleEnCours = articleEnCours; }
    public String getTermeRecherche() { return termeRecherche; }
    public void setTermeRecherche(String termeRecherche) { this.termeRecherche = termeRecherche; }
}
