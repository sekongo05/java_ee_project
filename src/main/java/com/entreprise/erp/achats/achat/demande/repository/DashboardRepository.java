package com.entreprise.erp.achats.achat.demande.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.socle.entity.enums.Decision;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;
import com.entreprise.erp.achats.socle.entity.enums.StatutFacture;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Requêtes d'agrégation en lecture seule pour le tableau de bord (F11).
 * Toutes les requêtes utilisent des paramètres nommés ; aucune n'écrit en base.
 */
@Stateless
public class DashboardRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    // ------------------------------------------------------------ Demandes d'achat

    public long countDemandesDe(Long createurId, Collection<StatutDA> statuts) {
        return em.createQuery("SELECT COUNT(d) FROM DemandeAchat d "
                        + "WHERE d.creePar.id = :createurId AND d.statut IN :statuts", Long.class)
                .setParameter("createurId", createurId)
                .setParameter("statuts", statuts)
                .getSingleResult();
    }

    public BigDecimal sumMontantDemandesDe(Long createurId, Collection<StatutDA> statuts) {
        return em.createQuery("SELECT SUM(d.montantTotal) FROM DemandeAchat d "
                        + "WHERE d.creePar.id = :createurId AND d.statut IN :statuts", BigDecimal.class)
                .setParameter("createurId", createurId)
                .setParameter("statuts", statuts)
                .getSingleResult();
    }

    public long countDemandes(Collection<StatutDA> statuts) {
        return em.createQuery("SELECT COUNT(d) FROM DemandeAchat d WHERE d.statut IN :statuts", Long.class)
                .setParameter("statuts", statuts)
                .getSingleResult();
    }

    public List<DemandeAchat> findDernieresDemandesDe(Long createurId, int max) {
        return em.createQuery("SELECT d FROM DemandeAchat d JOIN FETCH d.creePar "
                        + "WHERE d.creePar.id = :createurId ORDER BY d.dateCreation DESC", DemandeAchat.class)
                .setParameter("createurId", createurId)
                .setMaxResults(max)
                .getResultList();
    }

    // ------------------------------------------------------------ Validations (file « À valider »)

    /** Étapes EN_ATTENTE dont le niveau est rattaché au rôle via la table des seuils. */
    public long countValidationsEnAttentePourRole(Role role) {
        return em.createQuery("SELECT COUNT(v) FROM Validation v WHERE v.decision = :decision "
                        + "AND v.niveau IN (SELECT s.niveau FROM SeuilValidation s WHERE s.roleRequis = :role)",
                        Long.class)
                .setParameter("decision", Decision.EN_ATTENTE)
                .setParameter("role", role)
                .getSingleResult();
    }

    public BigDecimal sumMontantValidationsEnAttentePourRole(Role role) {
        return em.createQuery("SELECT SUM(v.document.montantTotal) FROM Validation v WHERE v.decision = :decision "
                        + "AND v.niveau IN (SELECT s.niveau FROM SeuilValidation s WHERE s.roleRequis = :role)",
                        BigDecimal.class)
                .setParameter("decision", Decision.EN_ATTENTE)
                .setParameter("role", role)
                .getSingleResult();
    }

    public long countValidationsEnAttente() {
        return em.createQuery("SELECT COUNT(v) FROM Validation v WHERE v.decision = :decision", Long.class)
                .setParameter("decision", Decision.EN_ATTENTE)
                .getSingleResult();
    }

    // ------------------------------------------------------------ Devis & Bons de commande

    public long countDevis(StatutDevis statut) {
        return em.createQuery("SELECT COUNT(d) FROM Devis d WHERE d.statut = :statut", Long.class)
                .setParameter("statut", statut)
                .getSingleResult();
    }

    public long countBonsCommande(Collection<StatutBC> statuts) {
        return em.createQuery("SELECT COUNT(b) FROM BonCommande b WHERE b.statut IN :statuts", Long.class)
                .setParameter("statuts", statuts)
                .getSingleResult();
    }

    public BigDecimal sumMontantBonsCommande(Collection<StatutBC> statuts) {
        return em.createQuery("SELECT SUM(b.montantTotal) FROM BonCommande b WHERE b.statut IN :statuts",
                        BigDecimal.class)
                .setParameter("statuts", statuts)
                .getSingleResult();
    }

    // ------------------------------------------------------------ Réceptions & Factures

    public long countReceptionsDepuis(LocalDateTime depuis) {
        return em.createQuery("SELECT COUNT(r) FROM Reception r WHERE r.dateReception >= :depuis", Long.class)
                .setParameter("depuis", depuis)
                .getSingleResult();
    }

    public long countFactures(StatutFacture statut) {
        return em.createQuery("SELECT COUNT(f) FROM Facture f WHERE f.statut = :statut", Long.class)
                .setParameter("statut", statut)
                .getSingleResult();
    }

    public BigDecimal sumMontantTTCFactures(StatutFacture statut) {
        return em.createQuery("SELECT SUM(f.montantTTC) FROM Facture f WHERE f.statut = :statut", BigDecimal.class)
                .setParameter("statut", statut)
                .getSingleResult();
    }

    // ------------------------------------------------------------ Référentiel & administration

    public long countFournisseurs(StatutFournisseur statut) {
        return em.createQuery("SELECT COUNT(f) FROM Fournisseur f WHERE f.statut = :statut", Long.class)
                .setParameter("statut", statut)
                .getSingleResult();
    }

    public long countUtilisateursActifs() {
        return em.createQuery("SELECT COUNT(u) FROM Utilisateur u WHERE u.actif = true", Long.class)
                .getSingleResult();
    }
}
