package com.entreprise.erp.achats.socle.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.entity.LigneCommande;
import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.entity.LigneDemande;
import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.achat.devis.entity.LigneDevis;
import com.entreprise.erp.achats.admin.audit.entity.JournalAudit;
import com.entreprise.erp.achats.admin.utilisateur.entity.Service;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.utilisateur.service.MotDePasseHasher;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.entity.Validation;
import com.entreprise.erp.achats.finance.facture.entity.Facture;
import com.entreprise.erp.achats.logistique.reception.entity.LigneReception;
import com.entreprise.erp.achats.logistique.reception.entity.Reception;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.socle.entity.DocumentValidable;
import com.entreprise.erp.achats.socle.entity.enums.Decision;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;
import com.entreprise.erp.achats.socle.entity.enums.StatutFacture;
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
    private static final String DEFAULT_ADMIN_PASSWORD = "nova@123";
    private static final int ADMIN_PASSWORD_MIN_LENGTH = 8;

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    @Inject
    private MotDePasseHasher motDePasseHasher;

    @PostConstruct
    public void init() {
        String initialPassword = resolveInitialPassword();
        initAdminInitial(initialPassword);
        initSeuils();
        initDonneesDemonstration(initialPassword);
    }

    private String resolveInitialPassword() {
        String envPassword = System.getenv(ADMIN_PASSWORD_ENV);
        String password = (envPassword == null || envPassword.isBlank()) ? DEFAULT_ADMIN_PASSWORD : envPassword;
        if (password.length() < ADMIN_PASSWORD_MIN_LENGTH) {
            throw new IllegalStateException(ADMIN_PASSWORD_ENV
                    + " doit contenir au moins " + ADMIN_PASSWORD_MIN_LENGTH
                    + " caractères pour créer le compte administrateur initial.");
        }
        return password;
    }

    private void initAdminInitial(String initialPassword) {
        Long userCount = em.createQuery("SELECT COUNT(u) FROM Utilisateur u", Long.class).getSingleResult();
        if (userCount == 0L) {
            Service direction = findOrCreateService("Direction Générale");
            findOrCreateUtilisateur("Administrateur", "novabuy@gmail.com", initialPassword, Role.ADMINISTRATEUR, direction);
        }
    }

    private void initSeuils() {
        Long seuilCount = em.createQuery("SELECT COUNT(s) FROM SeuilValidation s", Long.class).getSingleResult();
        if (seuilCount == 0L) {
            initDefaultSeuils(TypeDocument.DEMANDE_ACHAT);
            initDefaultSeuils(TypeDocument.BON_COMMANDE);
        }
    }

    private void initDonneesDemonstration(String initialPassword) {
        Long articleCount = em.createQuery("SELECT COUNT(a) FROM Article a", Long.class).getSingleResult();
        if (articleCount != 0L) {
            return;
        }

        Service direction = findOrCreateService("Direction Générale");
        Service finance = findOrCreateService("Direction Financière");
        Service informatique = findOrCreateService("Direction Informatique");
        Service achats = findOrCreateService("Service Achats");
        Service logistique = findOrCreateService("Logistique & Magasin");

        Utilisateur demandeur = findOrCreateUtilisateur("Kouassi Marc", "demandeur@novabuy.com", initialPassword, Role.DEMANDEUR, informatique);
        Utilisateur chef = findOrCreateUtilisateur("Diallo Fatou", "chef@novabuy.com", initialPassword, Role.CHEF_SERVICE, informatique);
        Utilisateur acheteur = findOrCreateUtilisateur("Traoré Moussa", "acheteur@novabuy.com", initialPassword, Role.ACHETEUR, achats);
        Utilisateur daf = findOrCreateUtilisateur("Koné Aminata", "daf@novabuy.com", initialPassword, Role.DAF, finance);
        findOrCreateUtilisateur("Bamba Ibrahim", "dg@novabuy.com", initialPassword, Role.DG, direction);
        Utilisateur magasinier = findOrCreateUtilisateur("Ouattara Paul", "magasinier@novabuy.com", initialPassword, Role.MAGASINIER, logistique);
        Utilisateur comptable = findOrCreateUtilisateur("N'Guessan Claire", "comptable@novabuy.com", initialPassword, Role.COMPTABLE, finance);

        Article pc = createArticle("ART-IT-001", "Ordinateur portable professionnel 15\"", "Unité", new BigDecimal("450000.00"));
        Article ecran = createArticle("ART-IT-002", "Écran LED 27\" Full HD", "Unité", new BigDecimal("145000.00"));
        Article imprimante = createArticle("ART-IT-003", "Imprimante laser multifonction réseau", "Unité", new BigDecimal("280000.00"));
        Article onduleur = createArticle("ART-IT-004", "Onduleur 1500VA Line-Interactive", "Unité", new BigDecimal("85000.00"));
        Article papier = createArticle("ART-BUR-001", "Ramette papier A4 80g (Carton de 5)", "Carton", new BigDecimal("18500.00"));
        Article chaise = createArticle("ART-BUR-002", "Chaise de bureau ergonomique", "Unité", new BigDecimal("95000.00"));
        createArticle("ART-BUR-003", "Bureau direction bois & métal", "Unité", new BigDecimal("320000.00"));
        Article toner = createArticle("ART-LOG-001", "Lot de cartouches toner noir", "Lot", new BigDecimal("65000.00"));

        Fournisseur techSolutions = createFournisseur("TechSolutions Afrique SARL", "contact@techsolutions.ci", "+225 01 02 03 04 05", StatutFournisseur.ACTIF);
        Fournisseur buroEquip = createFournisseur("BuroEquip Pro SA", "ventes@buroequip.ci", "+225 05 06 07 08 09", StatutFournisseur.ACTIF);
        Fournisseur globalSupply = createFournisseur("Global Supply Distribution", "commercial@globalsupply.ci", "+225 07 08 09 10 11", StatutFournisseur.ACTIF);
        Fournisseur ivoireMobilier = createFournisseur("Ivoire Mobilier & Services", "devis@ivoiremobilier.ci", "+225 07 11 22 33 44", StatutFournisseur.ACTIF);
        createFournisseur("Express Fournitures Ancien", "info@expressfournitures.ci", "+225 01 99 88 77 66", StatutFournisseur.SUSPENDU);

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();

        // Cycle 1 : DA-2026-0001 -> BC-2026-0001 -> REC-2026-0001 -> FAC-TS-2026-014 (PAYEE)
        DemandeAchat da1 = createDA("DA-2026-0001", "Renouvellement de 2 ordinateurs portables pour l'équipe développement",
                StatutDA.EN_COMMANDE, new BigDecimal("900000.00"), demandeur, now.minusDays(12));
        addLigneDA(da1, pc, 2, new BigDecimal("450000.00"), "Configuration 16 Go RAM / SSD 512 Go");
        addValidation(da1, 1, chef, Decision.APPROUVE, now.minusDays(11), "Besoin validé pour l'équipe technique");
        addValidation(da1, 2, daf, Decision.APPROUVE, now.minusDays(11), "Budget IT disponible");

        Devis dev1 = createDevis("DEV-2026-0001", da1, techSolutions, today.plusDays(30), new BigDecimal("880000.00"), true, StatutDevis.RETENU);
        addLigneDevis(dev1, pc, 2, new BigDecimal("440000.00"));
        Devis dev2 = createDevis("DEV-2026-0002", da1, globalSupply, today.plusDays(30), new BigDecimal("920000.00"), false, StatutDevis.REFUSE);
        addLigneDevis(dev2, pc, 2, new BigDecimal("460000.00"));

        BonCommande bc1 = createBC("BC-2026-0001", dev1, techSolutions, today.minusDays(3), StatutBC.FACTURE, new BigDecimal("880000.00"), acheteur, now.minusDays(10));
        LigneCommande lc1 = addLigneBC(bc1, pc, 2, new BigDecimal("440000.00"));
        addValidation(bc1, 1, chef, Decision.APPROUVE, now.minusDays(9), "Offre TechSolutions retenue");
        addValidation(bc1, 2, daf, Decision.APPROUVE, now.minusDays(9), "Bon pour commande");

        Reception rec1 = createReception("REC-2026-0001", bc1, magasinier, now.minusDays(4), "Livraison complète et conforme, cartons intacts");
        addLigneReception(rec1, lc1, 2, 0);

        Facture fac1 = createFacture("FAC-TS-2026-014", bc1, techSolutions, comptable, today.minusDays(3), today.plusDays(27), today.minusDays(1),
                new BigDecimal("880000.00"), StatutFacture.PAYEE);

        // Cycle 2 : DA-2026-0002 -> BC-2026-0002 (PARTIELLEMENT_RECU) -> FAC-BE-2026-089 (ECART)
        DemandeAchat da2 = createDA("DA-2026-0002", "Équipement de 2 postes en écrans 27 pouces Full HD",
                StatutDA.EN_COMMANDE, new BigDecimal("290000.00"), demandeur, now.minusDays(9));
        addLigneDA(da2, ecran, 2, new BigDecimal("145000.00"), "Avec câbles HDMI inclus");
        addValidation(da2, 1, chef, Decision.APPROUVE, now.minusDays(8), "Conforme aux standards postes de travail");
        addValidation(da2, 2, daf, Decision.APPROUVE, now.minusDays(8), "Accord financier");

        Devis dev3 = createDevis("DEV-2026-0003", da2, buroEquip, today.plusDays(25), new BigDecimal("280000.00"), true, StatutDevis.RETENU);
        addLigneDevis(dev3, ecran, 2, new BigDecimal("140000.00"));
        Devis dev4 = createDevis("DEV-2026-0004", da2, techSolutions, today.plusDays(25), new BigDecimal("295000.00"), false, StatutDevis.REFUSE);
        addLigneDevis(dev4, ecran, 2, new BigDecimal("147500.00"));

        BonCommande bc2 = createBC("BC-2026-0002", dev3, buroEquip, today.minusDays(1), StatutBC.PARTIELLEMENT_RECU, new BigDecimal("280000.00"), acheteur, now.minusDays(7));
        LigneCommande lc2 = addLigneBC(bc2, ecran, 2, new BigDecimal("140000.00"));
        addValidation(bc2, 1, chef, Decision.APPROUVE, now.minusDays(6), "OK");
        addValidation(bc2, 2, daf, Decision.APPROUVE, now.minusDays(6), "OK");

        Reception rec2 = createReception("REC-2026-0002", bc2, magasinier, now.minusDays(2), "Livraison partielle : 1 écran livré sur 2, reliquat attendu");
        addLigneReception(rec2, lc2, 1, 0);

        Facture fac2 = createFacture("FAC-BE-2026-089", bc2, buroEquip, comptable, today.minusDays(1), today.plusDays(29), null,
                new BigDecimal("280000.00"), StatutFacture.ECART);

        // Cycle 3 : DA-2026-0003 (VALIDEE avec 1 devis -> prêt pour démo F06/F07)
        DemandeAchat da3 = createDA("DA-2026-0003", "Achat de fournitures papier et 3 chaises ergonomiques",
                StatutDA.VALIDEE, new BigDecimal("359000.00"), demandeur, now.minusDays(6));
        addLigneDA(da3, papier, 4, new BigDecimal("18500.00"), "Stock trimestriel direction informatique");
        addLigneDA(da3, chaise, 3, new BigDecimal("95000.00"), "Dossier respirant réglable");
        addValidation(da3, 1, chef, Decision.APPROUVE, now.minusDays(5), "Validé");
        addValidation(da3, 2, daf, Decision.APPROUVE, now.minusDays(5), "Approuvé pour mise en concurrence");

        Devis dev5 = createDevis("DEV-2026-0005", da3, ivoireMobilier, today.plusDays(20), new BigDecimal("350000.00"), false, StatutDevis.RECU);
        addLigneDevis(dev5, papier, 4, new BigDecimal("18000.00"));
        addLigneDevis(dev5, chaise, 3, new BigDecimal("92666.67"));

        // Cycle 4 : DA-2026-0004 (EN_VALIDATION -> prêt pour démo F05 / SoD)
        DemandeAchat da4 = createDA("DA-2026-0004", "Acquisition d'une imprimante laser réseau pour la comptabilité",
                StatutDA.EN_VALIDATION, new BigDecimal("280000.00"), demandeur, now.minusDays(3));
        addLigneDA(da4, imprimante, 1, new BigDecimal("280000.00"), "Recto-verso automatique et Ethernet");
        addValidation(da4, 1, null, Decision.EN_ATTENTE, null, null);
        addValidation(da4, 2, null, Decision.EN_ATTENTE, null, null);

        // Cycle 5 : DA-2026-0005 (BROUILLON -> prêt pour démo F04)
        DemandeAchat da5 = createDA("DA-2026-0005", "Achat d'un onduleur 1500VA pour sécuriser le serveur local",
                StatutDA.BROUILLON, new BigDecimal("85000.00"), demandeur, now.minusDays(1));
        addLigneDA(da5, onduleur, 1, new BigDecimal("85000.00"), "Protection coupures salle technique");

        // Cycle 6 : DA-2026-0006 -> BC-2026-0003 (APPROUVE -> prêt pour démo F08)
        DemandeAchat da6 = createDA("DA-2026-0006", "Réapprovisionnement en lots de cartouches toner noir",
                StatutDA.EN_COMMANDE, new BigDecimal("195000.00"), demandeur, now.minusDays(8));
        addLigneDA(da6, toner, 3, new BigDecimal("65000.00"), "Compatible parc imprimantes HP/Canon");
        addValidation(da6, 1, chef, Decision.APPROUVE, now.minusDays(7), "Stock critique");
        addValidation(da6, 2, daf, Decision.APPROUVE, now.minusDays(7), "Validé");

        Devis dev6 = createDevis("DEV-2026-0006", da6, globalSupply, today.plusDays(20), new BigDecimal("195000.00"), true, StatutDevis.RETENU);
        addLigneDevis(dev6, toner, 3, new BigDecimal("65000.00"));
        Devis dev7 = createDevis("DEV-2026-0007", da6, buroEquip, today.plusDays(20), new BigDecimal("204000.00"), false, StatutDevis.REFUSE);
        addLigneDevis(dev7, toner, 3, new BigDecimal("68000.00"));

        BonCommande bc3 = createBC("BC-2026-0003", dev6, globalSupply, today.plusDays(4), StatutBC.APPROUVE, new BigDecimal("195000.00"), acheteur, now.minusDays(5));
        addLigneBC(bc3, toner, 3, new BigDecimal("65000.00"));
        addValidation(bc3, 1, chef, Decision.APPROUVE, now.minusDays(4), "OK");
        addValidation(bc3, 2, daf, Decision.APPROUVE, now.minusDays(4), "Approuvé");

        em.flush();

        // Journal d'audit
        addAudit("DemandeAchat", da1.getId(), "CREATION", demandeur, now.minusDays(12), "Création de la DA-2026-0001 (900 000 FCFA)");
        addAudit("DemandeAchat", da1.getId(), "SOUMISSION", demandeur, now.minusDays(12), "Soumission de DA-2026-0001 en validation");
        addAudit("DemandeAchat", da1.getId(), "APPROBATION", chef, now.minusDays(11), "Validation niveau 1 (Chef de service) sur DA-2026-0001");
        addAudit("DemandeAchat", da1.getId(), "APPROBATION", daf, now.minusDays(11), "Validation niveau 2 (DAF) sur DA-2026-0001 — DA validée");
        addAudit("Devis", dev1.getId(), "SELECTION", acheteur, now.minusDays(10), "Sélection du devis DEV-2026-0001 (TechSolutions Afrique SARL)");
        addAudit("BonCommande", bc1.getId(), "CREATION", acheteur, now.minusDays(10), "Génération du bon de commande BC-2026-0001 (880 000 FCFA)");
        addAudit("Reception", rec1.getId(), "RECEPTION", magasinier, now.minusDays(4), "Réception totale REC-2026-0001 sur BC-2026-0001");
        addAudit("Facture", fac1.getId(), "PAIEMENT", comptable, now.minusDays(1), "Règlement effectué de la facture FAC-TS-2026-014 (880 000 FCFA)");
        addAudit("Reception", rec2.getId(), "RECEPTION", magasinier, now.minusDays(2), "Réception partielle REC-2026-0002 (1/2) sur BC-2026-0002");
        addAudit("Facture", fac2.getId(), "ECART_DETECTE", comptable, now.minusDays(1), "Écart détecté au rapprochement 3 voies sur FAC-BE-2026-089 (reçu 140 000 vs facturé 280 000)");
        addAudit("DemandeAchat", da4.getId(), "SOUMISSION", demandeur, now.minusDays(3), "Soumission de DA-2026-0004 (280 000 FCFA) en attente de validation");
        addAudit("DemandeAchat", da5.getId(), "CREATION", demandeur, now.minusDays(1), "Création du brouillon DA-2026-0005 (85 000 FCFA)");
    }

    private Service findOrCreateService(String nom) {
        List<Service> existants = em.createQuery("SELECT s FROM Service s WHERE s.nom = :nom", Service.class)
                .setParameter("nom", nom)
                .getResultList();
        if (!existants.isEmpty()) {
            return existants.get(0);
        }
        Service service = new Service(nom);
        em.persist(service);
        return service;
    }

    private Utilisateur findOrCreateUtilisateur(String nom, String email, String motDePasseClair, Role role, Service service) {
        List<Utilisateur> existants = em.createQuery("SELECT u FROM Utilisateur u WHERE u.email = :email", Utilisateur.class)
                .setParameter("email", email)
                .getResultList();
        if (!existants.isEmpty()) {
            return existants.get(0);
        }
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setNom(nom);
        utilisateur.setEmail(email);
        utilisateur.setMotDePasse(motDePasseHasher.hacher(motDePasseClair));
        utilisateur.setRole(role);
        utilisateur.setActif(true);
        utilisateur.setService(service);
        em.persist(utilisateur);
        return utilisateur;
    }

    private Article createArticle(String reference, String designation, String unite, BigDecimal prixIndicatif) {
        Article article = new Article();
        article.setReference(reference);
        article.setDesignation(designation);
        article.setUnite(unite);
        article.setPrixIndicatif(prixIndicatif);
        em.persist(article);
        return article;
    }

    private Fournisseur createFournisseur(String raisonSociale, String email, String telephone, StatutFournisseur statut) {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setRaisonSociale(raisonSociale);
        fournisseur.setEmail(email);
        fournisseur.setTelephone(telephone);
        fournisseur.setStatut(statut);
        em.persist(fournisseur);
        return fournisseur;
    }

    private DemandeAchat createDA(String numero, String motif, StatutDA statut, BigDecimal montantTotal,
                                  Utilisateur creePar, LocalDateTime dateCreation) {
        DemandeAchat da = new DemandeAchat();
        da.setNumero(numero);
        da.setMotif(motif);
        da.setStatut(statut);
        da.setMontantTotal(montantTotal);
        da.setCreePar(creePar);
        da.setDateCreation(dateCreation);
        em.persist(da);
        return da;
    }

    private void addLigneDA(DemandeAchat da, Article article, int quantite, BigDecimal prixEstime, String observation) {
        LigneDemande ligne = new LigneDemande();
        ligne.setDemandeAchat(da);
        ligne.setArticle(article);
        ligne.setQuantite(quantite);
        ligne.setPrixEstime(prixEstime);
        ligne.setObservation(observation);
        da.getLignes().add(ligne);
        em.persist(ligne);
    }

    private Devis createDevis(String numero, DemandeAchat da, Fournisseur fournisseur, LocalDate dateValidite,
                              BigDecimal montantTotal, boolean retenu, StatutDevis statut) {
        Devis devis = new Devis();
        devis.setNumero(numero);
        devis.setDemandeAchat(da);
        devis.setFournisseur(fournisseur);
        devis.setDateValidite(dateValidite);
        devis.setMontantTotal(montantTotal);
        devis.setRetenu(retenu);
        devis.setStatut(statut);
        em.persist(devis);
        return devis;
    }

    private void addLigneDevis(Devis devis, Article article, int quantite, BigDecimal prixUnitaire) {
        LigneDevis ligne = new LigneDevis();
        ligne.setDevis(devis);
        ligne.setArticle(article);
        ligne.setQuantite(quantite);
        ligne.setPrixUnitaire(prixUnitaire);
        ligne.setTva(BigDecimal.ZERO);
        devis.getLignes().add(ligne);
        em.persist(ligne);
    }

    private BonCommande createBC(String numero, Devis devis, Fournisseur fournisseur, LocalDate dateLivraisonPrevue,
                                 StatutBC statut, BigDecimal montantTotal, Utilisateur creePar, LocalDateTime dateCreation) {
        BonCommande bc = new BonCommande();
        bc.setNumero(numero);
        bc.setDevis(devis);
        bc.setFournisseur(fournisseur);
        bc.setDateLivraisonPrevue(dateLivraisonPrevue);
        bc.setStatut(statut);
        bc.setMontantTotal(montantTotal);
        bc.setCreePar(creePar);
        bc.setDateCreation(dateCreation);
        em.persist(bc);
        return bc;
    }

    private LigneCommande addLigneBC(BonCommande bc, Article article, int quantite, BigDecimal prixUnitaire) {
        LigneCommande ligne = new LigneCommande();
        ligne.setBonCommande(bc);
        ligne.setArticle(article);
        ligne.setQuantite(quantite);
        ligne.setPrixUnitaire(prixUnitaire);
        ligne.setTva(BigDecimal.ZERO);
        bc.getLignes().add(ligne);
        em.persist(ligne);
        return ligne;
    }

    private void addValidation(DocumentValidable document, int niveau, Utilisateur valideur, Decision decision,
                               LocalDateTime dateDecision, String commentaire) {
        Validation validation = new Validation();
        validation.setDocument(document);
        validation.setNiveau(niveau);
        validation.setValideur(valideur);
        validation.setDecision(decision);
        validation.setDateDecision(dateDecision);
        validation.setCommentaire(commentaire);
        em.persist(validation);
    }

    private Reception createReception(String numero, BonCommande bc, Utilisateur enregistrePar,
                                      LocalDateTime dateReception, String observation) {
        Reception reception = new Reception();
        reception.setNumero(numero);
        reception.setBonCommande(bc);
        reception.setEnregistrePar(enregistrePar);
        reception.setDateReception(dateReception);
        reception.setObservation(observation);
        em.persist(reception);
        return reception;
    }

    private void addLigneReception(Reception reception, LigneCommande ligneCommande, int qteRecue, int qteRefusee) {
        LigneReception ligne = new LigneReception();
        ligne.setReception(reception);
        ligne.setLigneCommande(ligneCommande);
        ligne.setQuantiteRecue(qteRecue);
        ligne.setQuantiteRefusee(qteRefusee);
        reception.getLignes().add(ligne);
        em.persist(ligne);
    }

    private Facture createFacture(String numeroFournisseur, BonCommande bc, Fournisseur fournisseur, Utilisateur enregistrePar,
                                  LocalDate dateFacture, LocalDate dateEcheance, LocalDate datePaiement,
                                  BigDecimal montant, StatutFacture statut) {
        Facture facture = new Facture();
        facture.setNumeroFournisseur(numeroFournisseur);
        facture.setBonCommande(bc);
        facture.setFournisseur(fournisseur);
        facture.setEnregistrePar(enregistrePar);
        facture.setDateFacture(dateFacture);
        facture.setDateEcheance(dateEcheance);
        facture.setDatePaiement(datePaiement);
        facture.setMontantHT(montant);
        facture.setMontantTTC(montant);
        facture.setStatut(statut);
        em.persist(facture);
        return facture;
    }

    private void addAudit(String entite, Long entiteId, String action, Utilisateur effectuePar,
                          LocalDateTime dateAction, String details) {
        JournalAudit audit = new JournalAudit();
        audit.setEntite(entite);
        audit.setEntiteId(entiteId);
        audit.setAction(action);
        audit.setEffectuePar(effectuePar);
        audit.setDateAction(dateAction);
        audit.setDetails(details);
        em.persist(audit);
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
