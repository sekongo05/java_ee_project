package com.entreprise.erp.achats.referentiel.article.service;

import java.math.BigDecimal;
import java.util.List;

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.referentiel.article.dto.ArticleDTO;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.article.repository.ArticleRepository;
import com.entreprise.erp.achats.referentiel.article.transformer.ArticleTransformer;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

@Stateless
public class ArticleService {

    @EJB
    private ArticleRepository articleRepository;

    @Inject
    private ArticleTransformer articleTransformer;

    @Inject
    private Event<AuditEvent> auditEvent;

    public List<ArticleDTO> lister() {
        return articleRepository.findAll().stream().map(articleTransformer::toDTO).toList();
    }

    public List<ArticleDTO> rechercher(String terme) {
        if (terme == null || terme.isBlank()) {
            return lister();
        }
        return articleRepository.rechercher(terme).stream().map(articleTransformer::toDTO).toList();
    }

    public ArticleDTO enregistrer(ArticleDTO dto, Utilisateur acteur) {
        verifierGestionnaire(acteur);
        valider(dto);
        String reference = dto.getReference().trim().toUpperCase(java.util.Locale.ROOT);
        if (articleRepository.existsByReference(reference, dto.getId())) {
            throw new MetierException("Cette référence d'article existe déjà.");
        }
        Article article = articleTransformer.toEntity(dto);
        article.setReference(reference);
        article.setDesignation(dto.getDesignation().trim());
        article.setUnite(dto.getUnite().trim());
        Article enregistre = articleRepository.enregistrer(article);
        auditEvent.fire(new AuditEvent("Article", enregistre.getId(), dto.getId() == null ? "CREATION" : "MODIFICATION",
                "Référentiel article : " + enregistre.getReference(), acteur));
        return articleTransformer.toDTO(enregistre);
    }

    public void supprimer(Long id, Utilisateur acteur) {
        verifierGestionnaire(acteur);
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new MetierException("L'article demandé est introuvable."));
        articleRepository.supprimer(id);
        auditEvent.fire(new AuditEvent("Article", id, "SUPPRESSION", "Article supprimé : " + article.getReference(),
                acteur));
    }

    private void valider(ArticleDTO dto) {
        if (dto == null || estVide(dto.getReference()) || estVide(dto.getDesignation()) || estVide(dto.getUnite())) {
            throw new MetierException("La référence, la désignation et l'unité de l'article sont obligatoires.");
        }
        if (dto.getPrixIndicatif() != null && dto.getPrixIndicatif().compareTo(BigDecimal.ZERO) < 0) {
            throw new MetierException("Le prix indicatif ne peut pas être négatif.");
        }
        if (dto.getId() != null && articleRepository.findById(dto.getId()).isEmpty()) {
            throw new MetierException("L'article à modifier est introuvable.");
        }
    }

    private boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }

    private void verifierGestionnaire(Utilisateur acteur) {
        if (acteur == null || (!Role.ADMINISTRATEUR.equals(acteur.getRole()) && !Role.ACHETEUR.equals(acteur.getRole()))) {
            throw new MetierException("Vous n'êtes pas autorisé à gérer le catalogue d'articles.");
        }
    }
}
