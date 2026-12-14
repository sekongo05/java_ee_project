package com.entreprise.erp.achats.finance.facture.repository;

import java.math.BigDecimal;
import java.util.List;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.finance.facture.entity.Facture;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Accès aux données Facture (F09, F10). */
@Stateless
public class FactureRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public Facture save(Facture facture) {
        if (facture.getId() == null) {
            em.persist(facture);
            return facture;
        }
        return em.merge(facture);
    }

    public Facture findById(Long id) {
        return em.find(Facture.class, id);
    }

    public List<Facture> findAll() {
        return em.createQuery(
                "SELECT f FROM Facture f ORDER BY f.dateFacture DESC, f.id DESC", Facture.class)
                .getResultList();
    }

    public BonCommande findCommandeById(Long commandeId) {
        return em.find(BonCommande.class, commandeId);
    }

    /** Vrai si une facture portant ce numéro fournisseur existe déjà pour la commande. */
    public boolean existe(String numeroFournisseur, Long commandeId) {
        return em.createQuery(
                "SELECT COUNT(f) FROM Facture f WHERE f.numeroFournisseur = :numero "
                + "AND f.bonCommande.id = :commandeId", Long.class)
                .setParameter("numero", numeroFournisseur)
                .setParameter("commandeId", commandeId)
                .getSingleResult() > 0;
    }

    /** Montant HT commandé : somme des (quantité × prix unitaire) des lignes de la commande. */
    public BigDecimal montantCommande(Long commandeId) {
        return em.createQuery(
                "SELECT COALESCE(SUM(lc.prixUnitaire * lc.quantite), 0) FROM LigneCommande lc "
                + "WHERE lc.bonCommande.id = :commandeId", BigDecimal.class)
                .setParameter("commandeId", commandeId)
                .getSingleResult();
    }

    /** Montant HT réellement reçu : somme des (quantité reçue × prix unitaire commandé). */
    public BigDecimal montantRecu(Long commandeId) {
        return em.createQuery(
                "SELECT COALESCE(SUM(lc.prixUnitaire * lr.quantiteRecue), 0) FROM LigneReception lr "
                + "JOIN lr.ligneCommande lc WHERE lc.bonCommande.id = :commandeId", BigDecimal.class)
                .setParameter("commandeId", commandeId)
                .getSingleResult();
    }

    /** Commandes ayant au moins une réception, donc facturables. */
    public List<BonCommande> commandesFacturables() {
        return em.createQuery(
                "SELECT c FROM BonCommande c WHERE c.statut IN :statuts ORDER BY c.numero",
                BonCommande.class)
                .setParameter("statuts", List.of(StatutBC.PARTIELLEMENT_RECU, StatutBC.RECU))
                .getResultList();
    }
}
