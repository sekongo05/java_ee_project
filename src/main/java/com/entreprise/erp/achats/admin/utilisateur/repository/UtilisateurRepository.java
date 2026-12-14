package com.entreprise.erp.achats.admin.utilisateur.repository;

import java.util.List;
import java.util.Optional;

import com.entreprise.erp.achats.admin.utilisateur.entity.Service;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class UtilisateurRepository {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    public List<Utilisateur> findAllUtilisateurs() {
        return em.createQuery("SELECT DISTINCT u FROM Utilisateur u LEFT JOIN FETCH u.service ORDER BY u.nom",
                Utilisateur.class).getResultList();
    }

    public Optional<Utilisateur> findUtilisateurById(Long id) {
        List<Utilisateur> resultats = em.createQuery(
                "SELECT u FROM Utilisateur u LEFT JOIN FETCH u.service WHERE u.id = :id", Utilisateur.class)
                .setParameter("id", id).getResultList();
        return resultats.stream().findFirst();
    }

    public Optional<Utilisateur> findByEmail(String email) {
        List<Utilisateur> resultats = em.createQuery(
                "SELECT u FROM Utilisateur u LEFT JOIN FETCH u.service WHERE LOWER(u.email) = :email",
                Utilisateur.class).setParameter("email", email.toLowerCase(java.util.Locale.ROOT))
                .setMaxResults(1).getResultList();
        return resultats.stream().findFirst();
    }

    public boolean emailExiste(String email, Long idExclu) {
        Long nombre;
        if (idExclu == null) {
            nombre = em.createQuery("SELECT COUNT(u) FROM Utilisateur u WHERE LOWER(u.email) = LOWER(:email)",
                    Long.class).setParameter("email", email).getSingleResult();
        } else {
            nombre = em.createQuery(
                    "SELECT COUNT(u) FROM Utilisateur u WHERE LOWER(u.email) = LOWER(:email) AND u.id <> :idExclu",
                    Long.class).setParameter("email", email).setParameter("idExclu", idExclu).getSingleResult();
        }
        return nombre > 0;
    }

    public Utilisateur enregistrerUtilisateur(Utilisateur utilisateur) {
        if (utilisateur.getId() == null) {
            em.persist(utilisateur);
            return utilisateur;
        }
        return em.merge(utilisateur);
    }

    public long compterUtilisateursDuService(Long serviceId) {
        return em.createQuery("SELECT COUNT(u) FROM Utilisateur u WHERE u.service.id = :serviceId", Long.class)
                .setParameter("serviceId", serviceId).getSingleResult();
    }

    public List<Service> findAllServices() {
        return em.createQuery("SELECT s FROM Service s ORDER BY s.nom", Service.class).getResultList();
    }

    public Optional<Service> findServiceById(Long id) {
        return Optional.ofNullable(em.find(Service.class, id));
    }

    public boolean nomServiceExiste(String nom, Long idExclu) {
        Long nombre;
        if (idExclu == null) {
            nombre = em.createQuery("SELECT COUNT(s) FROM Service s WHERE LOWER(s.nom) = LOWER(:nom)", Long.class)
                    .setParameter("nom", nom).getSingleResult();
        } else {
            nombre = em.createQuery(
                    "SELECT COUNT(s) FROM Service s WHERE LOWER(s.nom) = LOWER(:nom) AND s.id <> :idExclu",
                    Long.class).setParameter("nom", nom).setParameter("idExclu", idExclu).getSingleResult();
        }
        return nombre > 0;
    }

    public Service enregistrerService(Service service) {
        if (service.getId() == null) {
            em.persist(service);
            return service;
        }
        return em.merge(service);
    }

    public void supprimerService(Service service) {
        em.remove(em.contains(service) ? service : em.merge(service));
    }
}
