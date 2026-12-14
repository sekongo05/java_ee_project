package com.entreprise.erp.achats.logistique.reception.repository;

import java.util.List;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.entity.LigneCommande;
import com.entreprise.erp.achats.logistique.reception.entity.Reception;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;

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
                "SELECT r FROM Reception r WHERE r.bonCommande.id = :commandeId "
                + "ORDER BY r.dateReception DESC", Reception.class)
                .setParameter("commandeId", commandeId)
                .getResultList();
    }

    public BonCommande findCommandeById(Long commandeId) {
        return em.find(BonCommande.class, commandeId);
    }

    public LigneCommande findLigneCommandeById(Long ligneCommandeId) {
        return em.find(LigneCommande.class, ligneCommandeId);
    }

    /** Quantité déjà reçue pour une ligne de commande (cumul de toutes les réceptions). */
    public long quantiteDejaRecue(Long ligneCommandeId) {
        return em.createQuery(
                "SELECT COALESCE(SUM(l.quantiteRecue), 0) FROM LigneReception l "
                + "WHERE l.ligneCommande.id = :ligneId", Long.class)
                .setParameter("ligneId", ligneCommandeId)
                .getSingleResult();
    }

    /** Quantité reçue pour une ligne de commande jusqu'à une réception donnée (incluse). */
    public long quantiteRecueJusqua(Long ligneCommandeId, Long receptionId) {
        return em.createQuery(
                "SELECT COALESCE(SUM(l.quantiteRecue), 0) FROM LigneReception l "
                + "WHERE l.ligneCommande.id = :ligneId AND l.reception.id <= :receptionId", Long.class)
                .setParameter("ligneId", ligneCommandeId)
                .setParameter("receptionId", receptionId)
                .getSingleResult();
    }

    /** Commandes sur lesquelles on peut encore réceptionner. */
    public List<BonCommande> commandesAReceptionner() {
        return em.createQuery(
                "SELECT c FROM BonCommande c WHERE c.statut IN :statuts ORDER BY c.numero",
                BonCommande.class)
                .setParameter("statuts", List.of(StatutBC.ENVOYE, StatutBC.PARTIELLEMENT_RECU))
                .getResultList();
    }
}
