-- Script de pré-remplissage pour démonstration / soutenance NovaBuy
-- Usage (après démarrage de Docker) :
--   docker exec -i mini-erp-db psql -U erp_user -d mini_erp_achats < docker/seed-demo.sql

DO $$
DECLARE
    v_admin_pwd TEXT;
BEGIN
    IF EXISTS (SELECT 1 FROM articles) THEN
        RAISE NOTICE 'La base contient déjà des données de démonstration — aucune insertion effectuée.';
        RETURN;
    END IF;

    SELECT motdepasse INTO v_admin_pwd
    FROM utilisateurs
    WHERE role = 'ADMINISTRATEUR'
    ORDER BY id
    LIMIT 1;

    IF v_admin_pwd IS NULL THEN
        RAISE EXCEPTION 'Aucun compte administrateur trouvé. Attendez que WildFly ait terminé son démarrage avant d''exécuter ce script.';
    END IF;

    -- 1. Services (id=1 Direction Générale existe déjà)
    INSERT INTO services (id, nom) VALUES
        (2, 'Direction Financière'),
        (3, 'Direction Informatique'),
        (4, 'Service Achats'),
        (5, 'Logistique & Magasin')
    ON CONFLICT (id) DO NOTHING;

    -- 2. Utilisateurs (1 par rôle, même mot de passe que l'administrateur : nova@123)
    INSERT INTO utilisateurs (id, nom, email, motdepasse, role, actif, service_id) VALUES
        (2, 'Kouassi Marc',     'demandeur@novabuy.com',  v_admin_pwd, 'DEMANDEUR',    true, 3),
        (3, 'Diallo Fatou',     'chef@novabuy.com',       v_admin_pwd, 'CHEF_SERVICE', true, 3),
        (4, 'Traoré Moussa',    'acheteur@novabuy.com',   v_admin_pwd, 'ACHETEUR',     true, 4),
        (5, 'Koné Aminata',     'daf@novabuy.com',        v_admin_pwd, 'DAF',          true, 2),
        (6, 'Bamba Ibrahim',    'dg@novabuy.com',         v_admin_pwd, 'DG',           true, 1),
        (7, 'Ouattara Paul',    'magasinier@novabuy.com', v_admin_pwd, 'MAGASINIER',   true, 5),
        (8, 'N''Guessan Claire','comptable@novabuy.com',  v_admin_pwd, 'COMPTABLE',    true, 2)
    ON CONFLICT (id) DO NOTHING;

    -- 3. Articles (8 références couvrant les 3 tranches de seuils)
    INSERT INTO articles (id, reference, designation, unite, prixindicatif) VALUES
        (1, 'ART-IT-001',  'Ordinateur portable professionnel 15"',   'Unité',  450000.00),
        (2, 'ART-IT-002',  'Écran LED 27" Full HD',                   'Unité',  145000.00),
        (3, 'ART-IT-003',  'Imprimante laser multifonction réseau',   'Unité',  280000.00),
        (4, 'ART-IT-004',  'Onduleur 1500VA Line-Interactive',        'Unité',   85000.00),
        (5, 'ART-BUR-001', 'Ramette papier A4 80g (Carton de 5)',     'Carton',  18500.00),
        (6, 'ART-BUR-002', 'Chaise de bureau ergonomique',            'Unité',   95000.00),
        (7, 'ART-BUR-003', 'Bureau direction bois & métal',           'Unité',  320000.00),
        (8, 'ART-LOG-001', 'Lot de cartouches toner noir',            'Lot',     65000.00);

    -- 4. Fournisseurs (4 actifs + 1 suspendu)
    INSERT INTO fournisseurs (id, raisonsociale, email, telephone, statut) VALUES
        (1, 'TechSolutions Afrique SARL', 'contact@techsolutions.ci',    '+225 01 02 03 04 05', 'ACTIF'),
        (2, 'BuroEquip Pro SA',           'ventes@buroequip.ci',         '+225 05 06 07 08 09', 'ACTIF'),
        (3, 'Global Supply Distribution', 'commercial@globalsupply.ci',  '+225 07 08 09 10 11', 'ACTIF'),
        (4, 'Ivoire Mobilier & Services', 'devis@ivoiremobilier.ci',     '+225 07 11 22 33 44', 'ACTIF'),
        (5, 'Express Fournitures Ancien', 'info@expressfournitures.ci',  '+225 01 99 88 77 66', 'SUSPENDU');

    -- 5. Demandes d'Achat (IDs 1..6)
    INSERT INTO documents_validables (id, numero, datecreation, montanttotal, cree_par_id, version) VALUES
        (1, 'DA-2026-0001', NOW() - INTERVAL '12 days', 900000.00, 2, 0),
        (2, 'DA-2026-0002', NOW() - INTERVAL '9 days',  290000.00, 2, 0),
        (3, 'DA-2026-0003', NOW() - INTERVAL '6 days',  359000.00, 2, 0),
        (4, 'DA-2026-0004', NOW() - INTERVAL '3 days',  280000.00, 2, 0),
        (5, 'DA-2026-0005', NOW() - INTERVAL '1 day',    85000.00, 2, 0),
        (6, 'DA-2026-0006', NOW() - INTERVAL '8 days',  195000.00, 2, 0);

    INSERT INTO demandes_achat (id, motif, statut) VALUES
        (1, 'Renouvellement de 2 ordinateurs portables pour l''équipe développement', 'EN_COMMANDE'),
        (2, 'Équipement de 2 postes en écrans 27 pouces Full HD',                     'EN_COMMANDE'),
        (3, 'Achat de fournitures papier et 3 chaises ergonomiques',                  'VALIDEE'),
        (4, 'Acquisition d''une imprimante laser réseau pour la comptabilité',        'EN_VALIDATION'),
        (5, 'Achat d''un onduleur 1500VA pour sécuriser le serveur local',            'BROUILLON'),
        (6, 'Réapprovisionnement en lots de cartouches toner noir',                   'EN_COMMANDE');

    INSERT INTO lignes_demande (id, demande_achat_id, article_id, quantite, prixestime, observation) VALUES
        (1, 1, 1, 2, 450000.00, 'Configuration 16 Go RAM / SSD 512 Go'),
        (2, 2, 2, 2, 145000.00, 'Avec câbles HDMI inclus'),
        (3, 3, 5, 4,  18500.00, 'Stock trimestriel direction informatique'),
        (4, 3, 6, 3,  95000.00, 'Dossier respirant réglable'),
        (5, 4, 3, 1, 280000.00, 'Recto-verso automatique et Ethernet'),
        (6, 5, 4, 1,  85000.00, 'Protection coupures salle technique'),
        (7, 6, 8, 3,  65000.00, 'Compatible parc imprimantes HP/Canon');

    -- 6. Devis fournisseurs (F06)
    INSERT INTO devis (id, numero, demande_achat_id, fournisseur_id, datevalidite, montanttotal, retenu, statut) VALUES
        (1, 'DEV-2026-0001', 1, 1, CURRENT_DATE + 30, 880000.00, true,  'RETENU'),
        (2, 'DEV-2026-0002', 1, 3, CURRENT_DATE + 30, 920000.00, false, 'REFUSE'),
        (3, 'DEV-2026-0003', 2, 2, CURRENT_DATE + 25, 280000.00, true,  'RETENU'),
        (4, 'DEV-2026-0004', 2, 1, CURRENT_DATE + 25, 295000.00, false, 'REFUSE'),
        (5, 'DEV-2026-0005', 3, 4, CURRENT_DATE + 20, 350000.00, false, 'RECU'),
        (6, 'DEV-2026-0006', 6, 3, CURRENT_DATE + 20, 195000.00, true,  'RETENU'),
        (7, 'DEV-2026-0007', 6, 2, CURRENT_DATE + 20, 204000.00, false, 'REFUSE');

    INSERT INTO lignes_devis (id, devis_id, article_id, quantite, prixunitaire, tva) VALUES
        (1, 1, 1, 2, 440000.00, 0.00),
        (2, 2, 1, 2, 460000.00, 0.00),
        (3, 3, 2, 2, 140000.00, 0.00),
        (4, 4, 2, 2, 147500.00, 0.00),
        (5, 5, 5, 4,  18000.00, 0.00),
        (6, 5, 6, 3,  92666.67, 0.00),
        (7, 6, 8, 3,  65000.00, 0.00),
        (8, 7, 8, 3,  68000.00, 0.00);

    -- 7. Bons de Commande (IDs 7..9)
    INSERT INTO documents_validables (id, numero, datecreation, montanttotal, cree_par_id, version) VALUES
        (7, 'BC-2026-0001', NOW() - INTERVAL '10 days', 880000.00, 4, 0),
        (8, 'BC-2026-0002', NOW() - INTERVAL '7 days',  280000.00, 4, 0),
        (9, 'BC-2026-0003', NOW() - INTERVAL '5 days',  195000.00, 4, 0);

    INSERT INTO bons_commande (id, devis_id, fournisseur_id, datelivraisonprevue, statut) VALUES
        (7, 1, 1, CURRENT_DATE - 3, 'FACTURE'),
        (8, 3, 2, CURRENT_DATE - 1, 'PARTIELLEMENT_RECU'),
        (9, 6, 3, CURRENT_DATE + 4, 'APPROUVE');

    INSERT INTO lignes_commande (id, bon_commande_id, article_id, quantite, prixunitaire, tva) VALUES
        (1, 7, 1, 2, 440000.00, 0.00),
        (2, 8, 2, 2, 140000.00, 0.00),
        (3, 9, 8, 3,  65000.00, 0.00);

    -- 8. Validations multi-niveaux (F05)
    INSERT INTO validations (id, document_id, niveau, valideur_id, decision, datedecision, commentaire) VALUES
        (1,  1, 1, 3,    'APPROUVE',   NOW() - INTERVAL '11 days', 'Besoin validé pour l''équipe technique'),
        (2,  1, 2, 5,    'APPROUVE',   NOW() - INTERVAL '11 days', 'Budget IT disponible'),
        (3,  2, 1, 3,    'APPROUVE',   NOW() - INTERVAL '8 days',  'Conforme aux standards postes de travail'),
        (4,  2, 2, 5,    'APPROUVE',   NOW() - INTERVAL '8 days',  'Accord financier'),
        (5,  3, 1, 3,    'APPROUVE',   NOW() - INTERVAL '5 days',  'Validé'),
        (6,  3, 2, 5,    'APPROUVE',   NOW() - INTERVAL '5 days',  'Approuvé pour mise en concurrence'),
        (7,  4, 1, NULL, 'EN_ATTENTE', NULL, NULL),
        (8,  4, 2, NULL, 'EN_ATTENTE', NULL, NULL),
        (9,  6, 1, 3,    'APPROUVE',   NOW() - INTERVAL '7 days',  'Stock critique'),
        (10, 6, 2, 5,    'APPROUVE',   NOW() - INTERVAL '7 days',  'Validé'),
        (11, 7, 1, 3,    'APPROUVE',   NOW() - INTERVAL '9 days',  'Offre TechSolutions retenue'),
        (12, 7, 2, 5,    'APPROUVE',   NOW() - INTERVAL '9 days',  'Bon pour commande'),
        (13, 8, 1, 3,    'APPROUVE',   NOW() - INTERVAL '6 days',  'OK'),
        (14, 8, 2, 5,    'APPROUVE',   NOW() - INTERVAL '6 days',  'OK'),
        (15, 9, 1, 3,    'APPROUVE',   NOW() - INTERVAL '4 days',  'OK'),
        (16, 9, 2, 5,    'APPROUVE',   NOW() - INTERVAL '4 days',  'Approuvé');

    -- 9. Réceptions marchandises (F08)
    INSERT INTO receptions (id, numero, bon_commande_id, enregistre_par_id, datereception, observation) VALUES
        (1, 'REC-2026-0001', 7, 7, NOW() - INTERVAL '4 days', 'Livraison complète et conforme, cartons intacts'),
        (2, 'REC-2026-0002', 8, 7, NOW() - INTERVAL '2 days', 'Livraison partielle : 1 écran livré sur 2, reliquat attendu');

    INSERT INTO lignes_reception (id, reception_id, ligne_commande_id, quantiterecue, quantiterefusee) VALUES
        (1, 1, 1, 2, 0),
        (2, 2, 2, 1, 0);

    -- 10. Factures (F09 / F10)
    INSERT INTO factures (id, numerofournisseur, bon_commande_id, fournisseur_id, enregistre_par_id, datefacture, dateecheance, datepaiement, montantht, montantttc, statut, version) VALUES
        (1, 'FAC-TS-2026-014', 7, 1, 8, CURRENT_DATE - 3, CURRENT_DATE + 27, CURRENT_DATE - 1, 880000.00, 880000.00, 'PAYEE', 0),
        (2, 'FAC-BE-2026-089', 8, 2, 8, CURRENT_DATE - 1, CURRENT_DATE + 29, NULL,             280000.00, 280000.00, 'ECART', 0);

    -- 11. Journal d'audit (F05)
    INSERT INTO journal_audit (id, entite, entiteid, action, utilisateur_id, dateaction, details) VALUES
        (1,  'DemandeAchat', 1, 'CREATION',      2, NOW() - INTERVAL '12 days', 'Création de la DA-2026-0001 (900 000 FCFA)'),
        (2,  'DemandeAchat', 1, 'SOUMISSION',    2, NOW() - INTERVAL '12 days', 'Soumission de DA-2026-0001 en validation'),
        (3,  'DemandeAchat', 1, 'APPROBATION',   3, NOW() - INTERVAL '11 days', 'Validation niveau 1 (Chef de service) sur DA-2026-0001'),
        (4,  'DemandeAchat', 1, 'APPROBATION',   5, NOW() - INTERVAL '11 days', 'Validation niveau 2 (DAF) sur DA-2026-0001 — DA validée'),
        (5,  'Devis',        1, 'SELECTION',     4, NOW() - INTERVAL '10 days', 'Sélection du devis DEV-2026-0001 (TechSolutions Afrique SARL)'),
        (6,  'BonCommande',  7, 'CREATION',      4, NOW() - INTERVAL '10 days', 'Génération du bon de commande BC-2026-0001 (880 000 FCFA)'),
        (7,  'Reception',    1, 'RECEPTION',     7, NOW() - INTERVAL '4 days',  'Réception totale REC-2026-0001 sur BC-2026-0001'),
        (8,  'Facture',      1, 'PAIEMENT',      8, NOW() - INTERVAL '1 day',   'Règlement effectué de la facture FAC-TS-2026-014 (880 000 FCFA)'),
        (9,  'Reception',    2, 'RECEPTION',     7, NOW() - INTERVAL '2 days',  'Réception partielle REC-2026-0002 (1/2) sur BC-2026-0002'),
        (10, 'Facture',      2, 'ECART_DETECTE', 8, NOW() - INTERVAL '1 day',   'Écart détecté au rapprochement 3 voies sur FAC-BE-2026-089 (reçu 140 000 vs facturé 280 000)'),
        (11, 'DemandeAchat', 4, 'SOUMISSION',    2, NOW() - INTERVAL '3 days',  'Soumission de DA-2026-0004 (280 000 FCFA) en attente de validation'),
        (12, 'DemandeAchat', 5, 'CREATION',      2, NOW() - INTERVAL '1 day',   'Création du brouillon DA-2026-0005 (85 000 FCFA)');

    -- 12. Resynchronisation des séquences PostgreSQL
    PERFORM setval(pg_get_serial_sequence('services',             'id'), (SELECT COALESCE(MAX(id), 1) FROM services));
    PERFORM setval(pg_get_serial_sequence('utilisateurs',         'id'), (SELECT COALESCE(MAX(id), 1) FROM utilisateurs));
    PERFORM setval(pg_get_serial_sequence('articles',             'id'), (SELECT COALESCE(MAX(id), 1) FROM articles));
    PERFORM setval(pg_get_serial_sequence('fournisseurs',         'id'), (SELECT COALESCE(MAX(id), 1) FROM fournisseurs));
    PERFORM setval(pg_get_serial_sequence('documents_validables', 'id'), (SELECT COALESCE(MAX(id), 1) FROM documents_validables));
    PERFORM setval(pg_get_serial_sequence('lignes_demande',       'id'), (SELECT COALESCE(MAX(id), 1) FROM lignes_demande));
    PERFORM setval(pg_get_serial_sequence('devis',                'id'), (SELECT COALESCE(MAX(id), 1) FROM devis));
    PERFORM setval(pg_get_serial_sequence('lignes_devis',         'id'), (SELECT COALESCE(MAX(id), 1) FROM lignes_devis));
    PERFORM setval(pg_get_serial_sequence('lignes_commande',      'id'), (SELECT COALESCE(MAX(id), 1) FROM lignes_commande));
    PERFORM setval(pg_get_serial_sequence('validations',          'id'), (SELECT COALESCE(MAX(id), 1) FROM validations));
    PERFORM setval(pg_get_serial_sequence('receptions',           'id'), (SELECT COALESCE(MAX(id), 1) FROM receptions));
    PERFORM setval(pg_get_serial_sequence('lignes_reception',     'id'), (SELECT COALESCE(MAX(id), 1) FROM lignes_reception));
    PERFORM setval(pg_get_serial_sequence('factures',             'id'), (SELECT COALESCE(MAX(id), 1) FROM factures));
    PERFORM setval(pg_get_serial_sequence('journal_audit',        'id'), (SELECT COALESCE(MAX(id), 1) FROM journal_audit));

    RAISE NOTICE 'Données de démonstration NovaBuy insérées avec succès.';
END $$;
