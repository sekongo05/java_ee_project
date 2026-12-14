package com.entreprise.erp.achats.admin.audit.repository;

import java.util.List;

import com.entreprise.erp.achats.admin.audit.entity.JournalAudit;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class AuditRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public JournalAudit save(JournalAudit entry) {
        em.persist(entry);
        return entry;
    }

    public List<JournalAudit> findAll() {
        return em.createQuery("SELECT j FROM JournalAudit j ORDER BY j.dateAction DESC", JournalAudit.class)
                .getResultList();
    }

    public List<JournalAudit> findByEntite(String entite, Long entiteId) {
        return em.createQuery(
                        "SELECT j FROM JournalAudit j WHERE j.entite = :entite AND j.entiteId = :id ORDER BY j.dateAction ASC",
                        JournalAudit.class)
                .setParameter("entite", entite)
                .setParameter("id", entiteId)
                .getResultList();
    }
}
