# Guide Développeur — Mini-ERP Achats & Fournisseurs (P2P)

Bienvenue sur le projet **Mini-ERP Achats & Fournisseurs** (Jakarta EE 11 / JSF PrimeFaces / JPA).
Ce guide contient tout ce qu'il faut pour démarrer, connaître **vos modules exacts** et travailler en équipe sans conflit.

---

## 1. Récupérer le projet & créer votre branche

1. Cloner le dépôt :
   ```bash
   git clone git@github.com:sekongo05/java_ee_project.git
   cd java_ee_project
   ```
   *(Ou en HTTPS : `https://github.com/sekongo05/java_ee_project.git`)*

2. **Créer votre propre branche** depuis `main` (ne jamais pousser directement sur `main`) :
   ```bash
   git checkout -b feat/mon-module
   ```

---

## 2. Lancer l'application en local (Docker)

Tout est préconfiguré (JDK 21, WildFly 35, PostgreSQL 16, datasource `MiniErpAchatsDS`) :

```bash
docker compose up --build
```

- **URL de l'app :** `http://localhost:8080/mini-erp-achats/login.xhtml`
- **Compte admin initial :** `admin@entreprise.local`. Choisissez son mot de passe via `MINIERP_ADMIN_PASSWORD` (12 caractères minimum) avant le premier démarrage ; ne partagez pas cette valeur dans Git.
- **Docker Compose :** créez un fichier `.env` local avec `MINIERP_ADMIN_PASSWORD` et `DB_PASSWORD` avant `docker compose up --build`.
- **Arrêter :** `docker compose down`

---

## 3. Règles importantes pour coder votre module

- **Où commencer ?** Dans Eclipse, faites `Cmd + H` / `Ctrl + H` (*File Search*) et cherchez `TODO (<VotrePrénom>)`.
- **Ordre d'implémentation :** `Repository` → `DTO` & `Transformer` → `Service` → `Controller` → `.xhtml`.
- **Base de données (Jakarta EE, pas Spring Boot) :**
  - Pas de `JpaRepository` : utilisez `EntityManager em` (`em.persist`, `em.merge`, `em.find`, `em.createQuery` avec `setParameter`).
  - Les transactions sont automatiques sur les EJB `@Stateless` (pas de `@Transactional`).
  - Ne modifiez **pas** les entités JPA (`entity/`) déjà en place : elles sont partagées par toute l'équipe.
- **Types & Conventions :**
  - Montants : **`BigDecimal`** (jamais `double` / `float`).
  - Dates : **`LocalDate`** ou **`LocalDateTime`** (jamais `java.util.Date` ni `@Temporal`).
  - Classes `Serializable` : garder `private static final long serialVersionUID = 1L;`.
  - Erreurs métier : lever `new MetierException("Message")` dans le `Service`, et l'afficher via `FacesMessage` dans le `Controller`.
  - Audit & Validation : réutiliser `Event<AuditEvent>` et `ValidationService` (déjà prêts dans le socle).

---

## 4. Vue d'ensemble des fonctionnalités (`F01` à `F11`)

| Code | Fonctionnalité | Responsable | État |
| :--- | :--- | :--- | :--- |
| **F01** | Utilisateurs, rôles, services & authentification | **Habib** | À faire |
| **F02** | Seuils de validation & quotas de devis | **Habib** | À faire |
| **F03** | Référentiel Articles & Fournisseurs | **Habib** | À faire |
| **F04** | Demandes d'Achat (DA) & numérotation (`DA`, `BC`, `REC`) | **Cherif** | À faire |
| **F05** | Validation multi-niveaux (SoD) & Journal d'audit | Lead Tech | **Déjà prêt** (à réutiliser) |
| **F06** | Devis, quota min. & comparatif | **Didia** | À faire |
| **F07** | Bons de Commande (BC) & Export PDF | **Didia** | À faire |
| **F08** | Réceptions marchandises (totales/partielles) | **Ashley** | À faire |
| **F09** | Facturation & rapprochement 3 voies | **Ashley** | À faire |
| **F10** | Gestion des écarts & règlement | **Ashley** | À faire |
| **F11** | Tableau de bord par rôle | **Cherif** | À faire |

---

## 5. Vos modules à implémenter (détail des fichiers par collaborateur)

### Habib — Administration & Référentiel (`F01`, `F02`, `F03`)
- **Module `admin/utilisateur` (`F01` — Utilisateurs, rôles & services + Authentification) :**
  - `admin/utilisateur/repository/UtilisateurRepository.java`
  - `admin/utilisateur/service/UtilisateurService.java` *(inclut `authentifier(email, motDePasse)` utilisé par `SessionController`)*
  - `admin/utilisateur/controller/AdminController.java`
  - `webapp/pages/admin/utilisateurs.xhtml`
- **Module `admin/validation` (`F02` — Paramétrage des seuils et quotas de devis) :**
  - `admin/utilisateur/controller/AdminController.java`
  - `webapp/pages/admin/seuils.xhtml`
- **Module `referentiel/article` (`F03` — Catalogue d'articles) :**
  - `referentiel/article/repository/ArticleRepository.java`
  - `referentiel/article/service/ArticleService.java`
  - `referentiel/article/controller/ArticleController.java`
  - `webapp/pages/referentiel/articles.xhtml`
- **Module `referentiel/fournisseur` (`F03` — Fournisseurs & statut ACTIF/SUSPENDU/INACTIF) :**
  - `referentiel/fournisseur/repository/FournisseurRepository.java`
  - `referentiel/fournisseur/service/FournisseurService.java`
  - `referentiel/fournisseur/controller/FournisseurController.java`
  - `webapp/pages/referentiel/fournisseurs.xhtml`

### Cherif — Demandes d'Achat, Numérotation & Dashboard (`F04`, `F11`)
- **Module `socle/util` (Génération des numéros séquentiels `DA`, `BC`, `REC`) :**
  - `socle/util/NumeroGenerator.java`
- **Module `achat/demande` (`F04` — Demandes d'Achat) :**
  - `achat/demande/dto/DemandeAchatDTO.java` & `LigneDemandeDTO.java`
  - `achat/demande/repository/DemandeAchatRepository.java`
  - `achat/demande/transformer/DemandeAchatTransformer.java`
  - `achat/demande/service/DemandeAchatService.java`
  - `achat/demande/controller/DemandeAchatController.java`
  - `webapp/pages/achat/demandes.xhtml` & `demande-detail.xhtml`
- **Module Tableau de bord (`F11` — Indicateurs par rôle) :**
  - `achat/demande/controller/DashboardController.java`
  - `webapp/dashboard.xhtml`

### Didia — Devis, Bons de Commande & Export PDF (`F06`, `F07`)
- **Module `achat/devis` (`F06` — Saisie, comparatif et sélection du devis retenu) :**
  - `achat/devis/dto/DevisDTO.java`
  - `achat/devis/repository/DevisRepository.java`
  - `achat/devis/transformer/DevisTransformer.java`
  - `achat/devis/service/DevisService.java`
  - `achat/devis/controller/DevisController.java`
  - `webapp/pages/achat/devis-comparatif.xhtml`
- **Module `achat/commande` (`F07` — Bons de Commande) :**
  - `achat/commande/dto/BonCommandeDTO.java`
  - `achat/commande/repository/CommandeRepository.java`
  - `achat/commande/transformer/CommandeTransformer.java`
  - `achat/commande/service/CommandeService.java`
  - `achat/commande/controller/CommandeController.java`
  - `webapp/pages/achat/commandes.xhtml` & `commande-detail.xhtml`
- **Module `socle/util` (`F07` — Export PDF officiel du Bon de Commande via OpenPDF) :**
  - `socle/util/PdfExportService.java`

### Ashley — Réceptions, Facturation & Règlement (`F08`, `F09`, `F10`)
- **Module `logistique/reception` (`F08` — Réceptions marchandises totales/partielles) :**
  - `logistique/reception/dto/ReceptionDTO.java`
  - `logistique/reception/repository/ReceptionRepository.java`
  - `logistique/reception/transformer/ReceptionTransformer.java`
  - `logistique/reception/service/ReceptionService.java`
  - `logistique/reception/controller/ReceptionController.java`
  - `webapp/pages/logistique/receptions.xhtml`
- **Module `finance/facture` (`F09`, `F10` — Facturation, rapprochement 3 voies & règlement) :**
  - `finance/facture/dto/FactureDTO.java`
  - `finance/facture/repository/FactureRepository.java`
  - `finance/facture/transformer/FactureTransformer.java`
  - `finance/facture/service/FactureService.java`
  - `finance/facture/controller/FactureController.java`
  - `webapp/pages/finance/factures.xhtml`

---

## 6. Avant d'ouvrir votre Pull Request

1. Vérifier que votre code compile sans erreur :
   ```bash
   mvn clean compile
   ```
2. Pousser votre branche sur GitHub :
   ```bash
   git push -u origin feat/mon-module
   ```
3. Ouvrir une **Pull Request** vers `main` sur GitHub (la CI vérifiera automatiquement le build).
