package com.entreprise.erp.achats.achat.commande.repository;

import java.util.List;
import java.util.Optional;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class CommandeRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public Optional<BonCommande> findById(Long id) {
        List<BonCommande> resultats = em.createQuery(
                        "SELECT DISTINCT b FROM BonCommande b "
                                + "JOIN FETCH b.fournisseur "
                                + "JOIN FETCH b.devis "
                                + "JOIN FETCH b.creePar "
                                + "LEFT JOIN FETCH b.lignes l "
                                + "LEFT JOIN FETCH l.article "
                                + "WHERE b.id = :id",
                        BonCommande.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList();
        return resultats.stream().findFirst();
    }

    public List<BonCommande> findAll() {
        return em.createQuery(
                        "SELECT b FROM BonCommande b "
                                + "JOIN FETCH b.fournisseur "
                                + "JOIN FETCH b.devis "
                                + "JOIN FETCH b.creePar "
                                + "ORDER BY b.dateCreation DESC",
                        BonCommande.class)
                .getResultList();
    }

    public boolean existsByDevisId(Long devisId) {
        Long count = em.createQuery(
                        "SELECT COUNT(b) FROM BonCommande b WHERE b.devis.id = :devisId",
                        Long.class)
                .setParameter("devisId", devisId)
                .getSingleResult();
        return count > 0;
    }

    public BonCommande save(BonCommande bonCommande) {
        if (bonCommande.getId() == null) {
            em.persist(bonCommande);
            return bonCommande;
        }
        return em.merge(bonCommande);
    }
}
