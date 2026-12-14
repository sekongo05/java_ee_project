package com.entreprise.erp.achats.achat.demande.repository;

import java.util.List;

import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.referentiel.article.entity.Article;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class DemandeAchatRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public DemandeAchat findById(Long id) {
        return em.find(DemandeAchat.class, id);
    }

    public List<DemandeAchat> findAll() {
        return em.createQuery(
                        "SELECT d FROM DemandeAchat d JOIN FETCH d.creePar ORDER BY d.dateCreation DESC",
                        DemandeAchat.class)
                .getResultList();
    }

    public List<DemandeAchat> findByCreateur(Long utilisateurId) {
        return em.createQuery(
                        "SELECT d FROM DemandeAchat d JOIN FETCH d.creePar "
                                + "WHERE d.creePar.id = :utilisateurId ORDER BY d.dateCreation DESC",
                        DemandeAchat.class)
                .setParameter("utilisateurId", utilisateurId)
                .getResultList();
    }

    public DemandeAchat save(DemandeAchat demande) {
        if (demande.getId() == null) {
            em.persist(demande);
            return demande;
        }
        return em.merge(demande);
    }

    public void delete(DemandeAchat demande) {
        em.remove(em.contains(demande) ? demande : em.merge(demande));
    }

    /**
     * Lecture seule du catalogue pour la saisie des lignes de DA.
     * (Le CRUD Articles reste du périmètre F03 / ArticleService.)
     */
    public Article findArticleById(Long articleId) {
        return em.find(Article.class, articleId);
    }

    public List<Article> findAllArticles() {
        return em.createQuery("SELECT a FROM Article a ORDER BY a.designation ASC", Article.class)
                .getResultList();
    }
}
