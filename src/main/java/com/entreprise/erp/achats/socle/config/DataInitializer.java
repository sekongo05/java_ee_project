package com.entreprise.erp.achats.socle.config;

import java.math.BigDecimal;

import com.entreprise.erp.achats.admin.utilisateur.entity.Service;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.utilisateur.service.MotDePasseHasher;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Singleton
@Startup
public class DataInitializer {

    private static final String ADMIN_PASSWORD_ENV = "MINIERP_ADMIN_PASSWORD";
    private static final String DEFAULT_ADMIN_PASSWORD = "nova@123";
    private static final int ADMIN_PASSWORD_MIN_LENGTH = 8;

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    @Inject
    private MotDePasseHasher motDePasseHasher;

    @PostConstruct
    public void init() {
        Long userCount = em.createQuery("SELECT COUNT(u) FROM Utilisateur u", Long.class).getSingleResult();
        if (userCount == 0L) {
            String envPassword = System.getenv(ADMIN_PASSWORD_ENV);
            String adminPassword = (envPassword == null || envPassword.isBlank()) ? DEFAULT_ADMIN_PASSWORD : envPassword;
            if (adminPassword.length() < ADMIN_PASSWORD_MIN_LENGTH) {
                throw new IllegalStateException(ADMIN_PASSWORD_ENV
                        + " doit contenir au moins " + ADMIN_PASSWORD_MIN_LENGTH
                        + " caractères pour créer le compte administrateur initial.");
            }

            Service direction = new Service("Direction Générale");
            em.persist(direction);

            Utilisateur admin = new Utilisateur();
            admin.setNom("Administrateur Système");
            admin.setEmail("novabuy@gmail.com");
            admin.setMotDePasse(motDePasseHasher.hacher(adminPassword));
            admin.setRole(Role.ADMINISTRATEUR);
            admin.setActif(true);
            admin.setService(direction);
            em.persist(admin);
        }

        Long seuilCount = em.createQuery("SELECT COUNT(s) FROM SeuilValidation s", Long.class).getSingleResult();
        if (seuilCount == 0L) {
            initDefaultSeuils(TypeDocument.DEMANDE_ACHAT);
            initDefaultSeuils(TypeDocument.BON_COMMANDE);
        }
    }

    private void initDefaultSeuils(TypeDocument type) {
        createSeuil(type, BigDecimal.ZERO, new BigDecimal("99999.99"), 1, Role.CHEF_SERVICE, 1);
        createSeuil(type, new BigDecimal("100000.00"), new BigDecimal("1000000.00"), 2, Role.DAF, 2);
        createSeuil(type, new BigDecimal("1000000.01"), null, 3, Role.DG, 3);
    }

    private void createSeuil(TypeDocument type, BigDecimal min, BigDecimal max, int niveau, Role role, int nbDevis) {
        SeuilValidation s = new SeuilValidation();
        s.setTypeDocument(type);
        s.setMontantMin(min);
        s.setMontantMax(max);
        s.setNiveau(niveau);
        s.setRoleRequis(role);
        s.setNbDevisMinimum(nbDevis);
        em.persist(s);
    }
}
