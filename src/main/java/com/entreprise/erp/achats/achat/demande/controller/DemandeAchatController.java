package com.entreprise.erp.achats.achat.demande.controller;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import com.entreprise.erp.achats.achat.demande.dto.DemandeAchatDTO;
import com.entreprise.erp.achats.achat.demande.dto.LigneDemandeDTO;
import com.entreprise.erp.achats.achat.demande.service.DemandeAchatService;
import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.socle.config.MetierException;

import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/**
 * Backing bean des pages {@code demandes.xhtml} (liste) et {@code demande-detail.xhtml}
 * (création / édition du brouillon / soumission). Chaque vue obtient sa propre instance.
 */
@Named
@ViewScoped
public class DemandeAchatController implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final String PAGE_LISTE = "/pages/achat/demandes.xhtml?faces-redirect=true";
    private static final String PAGE_DETAIL = "/pages/achat/demande-detail.xhtml?faces-redirect=true&id=";

    @EJB
    private DemandeAchatService demandeAchatService;

    @Inject
    private SessionController sessionController;

    private Long demandeId;
    private List<DemandeAchatDTO> demandes;
    private DemandeAchatDTO demande;
    private List<Article> articles;
    private LigneDemandeDTO nouvelleLigne = new LigneDemandeDTO();

    // ------------------------------------------------------------------ Chargement (f:viewAction)

    public void chargerListe() {
        executer(() -> demandes = demandeAchatService.listerPour(utilisateur()));
    }

    public void chargerDetail() {
        articles = demandeAchatService.listerArticles();
        if (demandeId == null) {
            demande = new DemandeAchatDTO();
            return;
        }
        executer(() -> demande = demandeAchatService.consulter(demandeId, utilisateur()));
    }

    // ------------------------------------------------------------------ Édition des lignes (en mémoire)

    public void onArticleChange() {
        Article article = trouverArticle(nouvelleLigne.getArticleId());
        if (article != null && article.getPrixIndicatif() != null) {
            nouvelleLigne.setPrixEstime(article.getPrixIndicatif());
        }
    }

    public void ajouterLigne() {
        Article article = trouverArticle(nouvelleLigne.getArticleId());
        if (article == null) {
            erreur("Veuillez sélectionner un article.");
            return;
        }
        if (nouvelleLigne.getQuantite() <= 0) {
            erreur("La quantité doit être strictement positive.");
            return;
        }
        if (nouvelleLigne.getPrixEstime() == null || nouvelleLigne.getPrixEstime().signum() < 0) {
            erreur("Le prix estimé doit être positif ou nul.");
            return;
        }
        nouvelleLigne.setArticleReference(article.getReference());
        nouvelleLigne.setArticleDesignation(article.getDesignation());
        nouvelleLigne.setArticleUnite(article.getUnite());
        demande.getLignes().add(nouvelleLigne);
        nouvelleLigne = new LigneDemandeDTO();
    }

    public void retirerLigne(LigneDemandeDTO ligne) {
        demande.getLignes().remove(ligne);
    }

    public BigDecimal getMontantTotalSaisi() {
        if (demande == null) {
            return BigDecimal.ZERO;
        }
        return demande.getLignes().stream()
                .map(LigneDemandeDTO::getMontantLigne)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ------------------------------------------------------------------ Actions métier

    public String enregistrer() {
        try {
            DemandeAchatDTO enregistree = demandeAchatService.enregistrerBrouillon(demande, utilisateur());
            succesApresRedirection("Brouillon " + enregistree.getNumero() + " enregistré.");
            return PAGE_DETAIL + enregistree.getId();
        } catch (MetierException e) {
            erreur(e.getMessage());
            return null;
        }
    }

    public String soumettre() {
        try {
            DemandeAchatDTO soumise = demandeAchatService.soumettre(demande.getId(), utilisateur());
            succesApresRedirection("Demande " + soumise.getNumero() + " soumise à validation.");
            return PAGE_DETAIL + soumise.getId();
        } catch (MetierException e) {
            erreur(e.getMessage());
            return null;
        }
    }

    public String supprimer() {
        return supprimer(demande.getId());
    }

    public String supprimer(Long id) {
        try {
            demandeAchatService.supprimer(id, utilisateur());
            succesApresRedirection("Brouillon supprimé.");
            return PAGE_LISTE;
        } catch (MetierException e) {
            erreur(e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------ État d'affichage

    /** Le brouillon n'est éditable que par son créateur (ou s'il s'agit d'une nouvelle DA). */
    public boolean isModifiable() {
        if (demande == null || !demande.isBrouillon()) {
            return false;
        }
        return demande.isNouvelle() || estCreateur(demande);
    }

    public boolean isSoumettable() {
        return isModifiable() && !demande.isNouvelle();
    }

    public boolean estCreateur(DemandeAchatDTO dto) {
        Utilisateur u = utilisateur();
        return u != null && Objects.equals(dto.getCreateurId(), u.getId());
    }

    // ------------------------------------------------------------------ Utilitaires

    private Utilisateur utilisateur() {
        return sessionController.getUtilisateurConnecte();
    }

    private Article trouverArticle(Long articleId) {
        if (articleId == null || articles == null) {
            return null;
        }
        return articles.stream().filter(a -> articleId.equals(a.getId())).findFirst().orElse(null);
    }

    private void executer(Runnable action) {
        try {
            action.run();
        } catch (MetierException e) {
            erreur(e.getMessage());
        }
    }

    private void erreur(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, message, ""));
    }

    private void succesApresRedirection(String message) {
        FacesContext context = FacesContext.getCurrentInstance();
        context.getExternalContext().getFlash().setKeepMessages(true);
        context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, message, ""));
    }

    // ------------------------------------------------------------------ Getters / Setters

    public Long getDemandeId() {
        return demandeId;
    }

    public void setDemandeId(Long demandeId) {
        this.demandeId = demandeId;
    }

    public List<DemandeAchatDTO> getDemandes() {
        return demandes;
    }

    public DemandeAchatDTO getDemande() {
        return demande;
    }

    public List<Article> getArticles() {
        return articles;
    }

    public LigneDemandeDTO getNouvelleLigne() {
        return nouvelleLigne;
    }

    public void setNouvelleLigne(LigneDemandeDTO nouvelleLigne) {
        this.nouvelleLigne = nouvelleLigne;
    }
}
