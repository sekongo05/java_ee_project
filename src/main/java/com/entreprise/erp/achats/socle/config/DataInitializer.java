package com.entreprise.erp.achats.socle.config;

import java.math.BigDecimal;

import com.entreprise.erp.achats.admin.utilisateur.entity.Service;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.utilisateur.service.MotDePasseHasher;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;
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
    private static final int ADMIN_PASSWORD_MIN_LENGTH = 12;

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    @Inject
    private MotDePasseHasher motDePasseHasher;

    @PostConstruct
    public void init() {
        initServicesEtUtilisateurs();
        initSeuils();
        initArticles();
        initFournisseurs();
    }

    private void initServicesEtUtilisateurs() {
        Long userCount = em.createQuery("SELECT COUNT(u) FROM Utilisateur u", Long.class).getSingleResult();
        if (userCount != 0L) {
            return;
        }

        String initialPassword = System.getenv(ADMIN_PASSWORD_ENV);
        if (initialPassword == null || initialPassword.length() < ADMIN_PASSWORD_MIN_LENGTH) {
            throw new IllegalStateException(ADMIN_PASSWORD_ENV
                    + " doit être défini et contenir au moins " + ADMIN_PASSWORD_MIN_LENGTH
                    + " caractères pour créer les comptes initiaux.");
        }

        Service direction = createService("Direction Générale");
        Service finance = createService("Direction Financière");
        Service informatique = createService("Direction Informatique");
        Service achats = createService("Service Achats");
        Service logistique = createService("Logistique & Magasin");

        createUtilisateur("Administrateur Système", "admin@entreprise.local", initialPassword, Role.ADMINISTRATEUR, direction);
        createUtilisateur("Kouassi Marc", "demandeur@entreprise.local", initialPassword, Role.DEMANDEUR, informatique);
        createUtilisateur("Diallo Fatou", "chef@entreprise.local", initialPassword, Role.CHEF_SERVICE, informatique);
        createUtilisateur("Traoré Moussa", "acheteur@entreprise.local", initialPassword, Role.ACHETEUR, achats);
        createUtilisateur("Koné Aminata", "daf@entreprise.local", initialPassword, Role.DAF, finance);
        createUtilisateur("Bamba Ibrahim", "dg@entreprise.local", initialPassword, Role.DG, direction);
        createUtilisateur("Ouattara Paul", "magasinier@entreprise.local", initialPassword, Role.MAGASINIER, logistique);
        createUtilisateur("N'Guessan Claire", "comptable@entreprise.local", initialPassword, Role.COMPTABLE, finance);
    }

    private void initSeuils() {
        Long seuilCount = em.createQuery("SELECT COUNT(s) FROM SeuilValidation s", Long.class).getSingleResult();
        if (seuilCount == 0L) {
            initDefaultSeuils(TypeDocument.DEMANDE_ACHAT);
            initDefaultSeuils(TypeDocument.BON_COMMANDE);
        }
    }

    private void initArticles() {
        Long articleCount = em.createQuery("SELECT COUNT(a) FROM Article a", Long.class).getSingleResult();
        if (articleCount != 0L) {
            return;
        }

        createArticle("ART-IT-001", "Ordinateur portable professionnel 15\"", "Unité", new BigDecimal("450000.00"));
        createArticle("ART-IT-002", "Écran LED 27\" Full HD", "Unité", new BigDecimal("145000.00"));
        createArticle("ART-IT-003", "Imprimante laser multifonction réseau", "Unité", new BigDecimal("280000.00"));
        createArticle("ART-BUR-001", "Ramette papier A4 80g (Carton de 5)", "Carton", new BigDecimal("18500.00"));
        createArticle("ART-BUR-002", "Chaise de bureau ergonomique", "Unité", new BigDecimal("95000.00"));
        createArticle("ART-LOG-001", "Lot de cartouches toner noir", "Lot", new BigDecimal("65000.00"));
    }

    private void initFournisseurs() {
        Long fournisseurCount = em.createQuery("SELECT COUNT(f) FROM Fournisseur f", Long.class).getSingleResult();
        if (fournisseurCount != 0L) {
            return;
        }

        createFournisseur("TechSolutions Afrique SARL", "contact@techsolutions.local", "+225 01 02 03 04 05");
        createFournisseur("BuroEquip Pro SA", "ventes@buroequip.local", "+225 05 06 07 08 09");
        createFournisseur("Global Supply Distribution", "commercial@globalsupply.local", "+225 07 08 09 10 11");
        createFournisseur("Ivoire Mobilier & Services", "devis@ivoiremobilier.local", "+225 07 11 22 33 44");
    }

    private Service createService(String nom) {
        Service service = new Service(nom);
        em.persist(service);
        return service;
    }

    private void createUtilisateur(String nom, String email, String motDePasseClair, Role role, Service service) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setNom(nom);
        utilisateur.setEmail(email);
        utilisateur.setMotDePasse(motDePasseHasher.hacher(motDePasseClair));
        utilisateur.setRole(role);
        utilisateur.setActif(true);
        utilisateur.setService(service);
        em.persist(utilisateur);
    }

    private void createArticle(String reference, String designation, String unite, BigDecimal prixIndicatif) {
        Article article = new Article();
        article.setReference(reference);
        article.setDesignation(designation);
        article.setUnite(unite);
        article.setPrixIndicatif(prixIndicatif);
        em.persist(article);
    }

    private void createFournisseur(String raisonSociale, String email, String telephone) {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setRaisonSociale(raisonSociale);
        fournisseur.setEmail(email);
        fournisseur.setTelephone(telephone);
        fournisseur.setStatut(StatutFournisseur.ACTIF);
        em.persist(fournisseur);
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
