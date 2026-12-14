package com.entreprise.erp.achats.referentiel.fournisseur.repository;

import java.util.List;
import java.util.Optional;

import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class FournisseurRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public List<Fournisseur> findAll() {
        return em.createQuery("SELECT f FROM Fournisseur f ORDER BY f.raisonSociale", Fournisseur.class)
                .getResultList();
    }

    public Optional<Fournisseur> findById(Long id) {
        return Optional.ofNullable(em.find(Fournisseur.class, id));
    }

    public List<Fournisseur> findByStatut(StatutFournisseur statut) {
        return em.createQuery(
                "SELECT f FROM Fournisseur f WHERE f.statut = :statut ORDER BY f.raisonSociale", Fournisseur.class)
                .setParameter("statut", statut)
                .getResultList();
    }

    public List<Fournisseur> rechercher(String terme) {
        String motif = "%" + terme.trim().toLowerCase() + "%";
        return em.createQuery(
                "SELECT f FROM Fournisseur f WHERE LOWER(f.raisonSociale) LIKE :motif "
                        + "OR LOWER(f.email) LIKE :motif OR LOWER(f.telephone) LIKE :motif "
                        + "ORDER BY f.raisonSociale", Fournisseur.class)
                .setParameter("motif", motif)
                .getResultList();
    }

    public boolean existsByRaisonSociale(String raisonSociale, Long idExclu) {
        Long nombre;
        if (idExclu == null) {
            nombre = em.createQuery(
                    "SELECT COUNT(f) FROM Fournisseur f WHERE LOWER(f.raisonSociale) = LOWER(:raisonSociale)",
                    Long.class).setParameter("raisonSociale", raisonSociale).getSingleResult();
        } else {
            nombre = em.createQuery(
                    "SELECT COUNT(f) FROM Fournisseur f WHERE LOWER(f.raisonSociale) = LOWER(:raisonSociale) "
                            + "AND f.id <> :idExclu", Long.class)
                    .setParameter("raisonSociale", raisonSociale).setParameter("idExclu", idExclu).getSingleResult();
        }
        return nombre > 0;
    }

    public Fournisseur enregistrer(Fournisseur fournisseur) {
        if (fournisseur.getId() == null) {
            em.persist(fournisseur);
            return fournisseur;
        }
        return em.merge(fournisseur);
    }

    public void supprimer(Long id) {
        findById(id).ifPresent(em::remove);
    }
}
