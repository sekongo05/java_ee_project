package com.entreprise.erp.achats.referentiel.article.repository;

import java.util.List;
import java.util.Optional;

import com.entreprise.erp.achats.referentiel.article.entity.Article;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class ArticleRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public List<Article> findAll() {
        return em.createQuery("SELECT a FROM Article a ORDER BY a.designation", Article.class)
                .getResultList();
    }

    public Optional<Article> findById(Long id) {
        return Optional.ofNullable(em.find(Article.class, id));
    }

    public Optional<Article> findByReference(String reference) {
        List<Article> resultats = em.createQuery(
                "SELECT a FROM Article a WHERE LOWER(a.reference) = LOWER(:reference)", Article.class)
                .setParameter("reference", reference)
                .setMaxResults(1)
                .getResultList();
        return resultats.stream().findFirst();
    }

    public boolean existsByReference(String reference, Long idExclu) {
        Long nombre;
        if (idExclu == null) {
            nombre = em.createQuery("SELECT COUNT(a) FROM Article a WHERE LOWER(a.reference) = LOWER(:reference)",
                    Long.class).setParameter("reference", reference).getSingleResult();
        } else {
            nombre = em.createQuery(
                    "SELECT COUNT(a) FROM Article a WHERE LOWER(a.reference) = LOWER(:reference) AND a.id <> :idExclu",
                    Long.class).setParameter("reference", reference).setParameter("idExclu", idExclu).getSingleResult();
        }
        return nombre > 0;
    }

    public List<Article> rechercher(String terme) {
        String motif = "%" + terme.trim().toLowerCase() + "%";
        return em.createQuery(
                "SELECT a FROM Article a WHERE LOWER(a.reference) LIKE :motif "
                        + "OR LOWER(a.designation) LIKE :motif ORDER BY a.designation", Article.class)
                .setParameter("motif", motif)
                .getResultList();
    }

    public Article enregistrer(Article article) {
        if (article.getId() == null) {
            em.persist(article);
            return article;
        }
        return em.merge(article);
    }

    public void supprimer(Long id) {
        findById(id).ifPresent(em::remove);
    }
}
