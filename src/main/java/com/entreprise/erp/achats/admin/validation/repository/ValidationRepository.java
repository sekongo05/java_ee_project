package com.entreprise.erp.achats.admin.validation.repository;

import java.util.List;

import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.entity.Validation;
import com.entreprise.erp.achats.socle.entity.DocumentValidable;
import com.entreprise.erp.achats.socle.entity.enums.Decision;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class ValidationRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public Validation findById(Long id) {
        return em.find(Validation.class, id);
    }

    public List<Validation> findByDocument(Long documentId) {
        return em.createQuery(
                        "SELECT v FROM Validation v WHERE v.document.id = :docId ORDER BY v.niveau ASC",
                        Validation.class)
                .setParameter("docId", documentId)
                .getResultList();
    }

    public List<Validation> findEnAttente() {
        List<Validation> enAttente = em.createQuery(
                        "SELECT v FROM Validation v WHERE v.decision = :decision ORDER BY v.document.dateCreation ASC",
                        Validation.class)
                .setParameter("decision", Decision.EN_ATTENTE)
                .getResultList();
        // La file « À valider » affiche le document et son créateur hors transaction (vue JSF) :
        // on initialise ces relations LAZY ici, sinon LazyInitializationException au rendu.
        for (Validation v : enAttente) {
            v.getDocument().getNumero();
            v.getDocument().getCreePar().getNom();
        }
        return enAttente;
    }

    public Validation save(Validation validation) {
        if (validation.getId() == null) {
            em.persist(validation);
            return validation;
        }
        return em.merge(validation);
    }

    public DocumentValidable updateDocument(DocumentValidable document) {
        return em.merge(document);
    }

    public List<SeuilValidation> findSeuilsByType(TypeDocument type) {
        return em.createQuery(
                        "SELECT s FROM SeuilValidation s WHERE s.typeDocument = :type ORDER BY s.niveau ASC",
                        SeuilValidation.class)
                .setParameter("type", type)
                .getResultList();
    }

    public List<SeuilValidation> findAllSeuils() {
        return em.createQuery(
                        "SELECT s FROM SeuilValidation s ORDER BY s.typeDocument, s.niveau ASC",
                        SeuilValidation.class)
                .getResultList();
    }

    public SeuilValidation saveSeuil(SeuilValidation seuil) {
        if (seuil.getId() == null) {
            em.persist(seuil);
            return seuil;
        }
        return em.merge(seuil);
    }

    public SeuilValidation findSeuilById(Long id) {
        return em.find(SeuilValidation.class, id);
    }

    public void deleteSeuil(SeuilValidation seuil) {
        em.remove(em.contains(seuil) ? seuil : em.merge(seuil));
    }
}
