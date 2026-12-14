package com.entreprise.erp.achats.logistique.reception.repository;

import java.math.BigDecimal;
import java.util.List;

import com.entreprise.erp.achats.entity.BonCommande;   // ADAPTER si le package diffère
import com.entreprise.erp.achats.entity.Reception;     // ADAPTER si le package diffère

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class ReceptionRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public Reception save(Reception reception) {
        if (reception.getId() == null) {
            em.persist(reception);
            return reception;
        }
        return em.merge(reception);
    }

    public Reception findById(Long id) {
        return em.find(Reception.class, id);
    }

    public List<Reception> findAll() {
        return em.createQuery(
                "SELECT r FROM Reception r ORDER BY r.dateReception DESC",
                Reception.class).getResultList();
    }

    public List<Reception> findByCommande(Long commandeId) {
        return em.createQuery(
                "SELECT r FROM Reception r WHERE r.commande.id = :commandeId "
                + "ORDER BY r.dateReception DESC", Reception.class)
                .setParameter("commandeId", commandeId)
                .getResultList();
    }

    /** Quantité déjà reçue pour une ligne de commande (cumul des réceptions). */
    public BigDecimal quantiteDejaRecue(Long ligneCommandeId) {
        return em.createQuery(
                "SELECT COALESCE(SUM(l.quantiteRecue), 0) FROM LigneReception l "
                + "WHERE l.ligneCommande.id = :ligneId", BigDecimal.class)
                .setParameter("ligneId", ligneCommandeId)
                .getSingleResult();
    }

    /** Commandes sur lesquelles on peut encore réceptionner. */
    public List<BonCommande> commandesAReceptionner() {
        return em.createQuery(
                "SELECT c FROM BonCommande c WHERE c.statut IN :statuts ORDER BY c.numero",
                BonCommande.class)
                .setParameter("statuts", List.of("ENVOYEE", "PARTIELLEMENT_RECUE")) // ADAPTER
                .getResultList();
    }
}