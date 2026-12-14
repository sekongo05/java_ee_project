package com.entreprise.erp.achats.achat.devis.repository;

import java.util.List;
import java.util.Optional;

import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class DevisRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public Optional<Devis> findById(Long id) {
        List<Devis> resultats = em.createQuery(
                        "SELECT DISTINCT d FROM Devis d "
                                + "JOIN FETCH d.demandeAchat "
                                + "JOIN FETCH d.fournisseur "
                                + "LEFT JOIN FETCH d.lignes l "
                                + "LEFT JOIN FETCH l.article "
                                + "WHERE d.id = :id",
                        Devis.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList();
        return resultats.stream().findFirst();
    }

    public List<Devis> findAll() {
        return em.createQuery(
                        "SELECT d FROM Devis d "
                                + "JOIN FETCH d.demandeAchat "
                                + "JOIN FETCH d.fournisseur "
                                + "ORDER BY d.id DESC",
                        Devis.class)
                .getResultList();
    }

    public List<Devis> findByDemandeAchatOrderByMontant(Long demandeAchatId) {
        return em.createQuery(
                        "SELECT DISTINCT d FROM Devis d "
                                + "JOIN FETCH d.demandeAchat "
                                + "JOIN FETCH d.fournisseur "
                                + "LEFT JOIN FETCH d.lignes l "
                                + "LEFT JOIN FETCH l.article "
                                + "WHERE d.demandeAchat.id = :daId "
                                + "ORDER BY d.montantTotal ASC",
                        Devis.class)
                .setParameter("daId", demandeAchatId)
                .getResultList();
    }

    public List<Devis> findRetenus() {
        return em.createQuery(
                        "SELECT d FROM Devis d "
                                + "JOIN FETCH d.demandeAchat "
                                + "JOIN FETCH d.fournisseur "
                                + "WHERE d.statut = :statut "
                                + "ORDER BY d.id DESC",
                        Devis.class)
                .setParameter("statut", StatutDevis.RETENU)
                .getResultList();
    }

    public long countByDemandeAchat(Long demandeAchatId) {
        return em.createQuery(
                        "SELECT COUNT(d) FROM Devis d WHERE d.demandeAchat.id = :daId",
                        Long.class)
                .setParameter("daId", demandeAchatId)
                .getSingleResult();
    }

    public boolean existsByNumero(String numero) {
        Long count = em.createQuery(
                        "SELECT COUNT(d) FROM Devis d WHERE LOWER(d.numero) = LOWER(:numero)",
                        Long.class)
                .setParameter("numero", numero)
                .getSingleResult();
        return count > 0;
    }

    public Devis save(Devis devis) {
        if (devis.getId() == null) {
            em.persist(devis);
            return devis;
        }
        return em.merge(devis);
    }
}
