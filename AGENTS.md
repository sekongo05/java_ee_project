# AGENTS.md — Règles Universelles du Projet `mini-erp-achats`

Ce fichier définit les règles d'architecture, de Clean Code, de sécurité, de tests et d'organisation d'équipe pour **tout assistant IA** travaillant sur ce dépôt.

---

## 1. Stack Technique & Environnement

- **Langage :** Java 21 (`<maven.compiler.release>21</maven.compiler.release>`)
- **Plateforme :** Jakarta EE 11 (`jakarta.*`, jamais `javax.*`) — package `.war`
- **Serveur d'applications :** WildFly 35 (`quay.io/wildfly/wildfly:35.0.1.Final-jdk21`)
- **UI :** Jakarta Faces (JSF) + PrimeFaces 14 + template `/WEB-INF/templates/layout.xhtml`
- **Persistance :** JPA 3.2 / Hibernate via JTA (`src/main/resources/META-INF/persistence.xml`, `miniErpAchatsPU`)
- **Base de données :** PostgreSQL 16 via DataSource JNDI `java:jboss/datasources/MiniErpAchatsDS` (pas d'`application.properties`)
- **Export PDF :** OpenPDF (`com.github.librepdf:openpdf`)
- **Tests :** JUnit 5 (`junit-jupiter`) + Mockito (`mockito-junit-jupiter`, `mockito-subclass`)
- **Conteneurisation :** `Dockerfile` + `docker-compose.yml` (`docker compose up --build`)

---

## 2. Architecture en couches (Package-by-Feature)

Chaque domaine (`admin`, `referentiel`, `achat`, `logistique`, `finance`) suit strictement cet ordre :

1. **`entity`** : Entités JPA pures (`@Entity`, `@Table`). Ne pas y placer de logique métier ni modifier les entités existantes sans coordination.
2. **`repository`** : EJB `@Stateless` injectant `@PersistenceContext(unitName = "miniErpAchatsPU") private EntityManager em;`.
   - **Interdit :** Spring Data `JpaRepository`, logique métier dans le repository.
3. **`dto` & `transformer`** : DTOs `Serializable` pour la couche JSF + conversion bidirectionnelle `Entity <-> DTO`.
4. **`service`** : EJB `@Stateless` portant la logique métier, les calculs, les transitions d'états et les transactions JTA automatiques.
   - **Interdit :** `@Transactional` de Spring.
   - Lever `new MetierException("Message clair en français")` en cas de violation métier.
5. **`controller`** : Backing beans JSF (`@Named`, `@ViewScoped` ou `@SessionScoped`, `implements Serializable`).
   - **Interdit :** injecter un `Repository` directement dans un `Controller` (toujours passer par le `Service`).
   - Capturer `MetierException` et afficher les retours via `FacesContext.getCurrentInstance().addMessage(...)` (`FacesMessage`).
6. **`webapp/pages/**/*.xhtml`** : Pages PrimeFaces/JSF utilisant `<ui:composition template="/WEB-INF/templates/layout.xhtml">`.

---

## 3. Conventions Java & Réutilisation du Socle

- **Montants financiers :** toujours `java.math.BigDecimal` (jamais `double` ou `float`).
- **Dates & heures :** toujours `java.time.LocalDate` ou `java.time.LocalDateTime` (jamais `java.util.Date` ni `@Temporal` qui est déprécié en JPA 3.2).
- **Sérialisation :** toute classe `Serializable` (entités, DTOs, contrôleurs, exceptions) doit déclarer `private static final long serialVersionUID = 1L;`.
- **Audit :** pour tracer une action métier critique, injecter `@Inject private Event<AuditEvent> auditEvent;` et émettre un `AuditEvent` (capturé après commit par `AuditListener`).
- **Validation multi-niveaux :** déléguer à `ValidationService` (déjà implémenté).

---

## 4. Sécurité Applicative (Obligatoire)

- **Requêtes JPQL / SQL :** toujours utiliser des paramètres nommés (`query.setParameter("param", valeur)`). **Interdiction absolue** de concaténer des entrées utilisateur dans `em.createQuery(...)` ou `em.createNativeQuery(...)`.
- **Protection XSS (JSF) :** ne jamais utiliser `escape="false"` sur des données saisies par l'utilisateur.
- **Authentification & Contrôle d'accès :**
  - Les routes privées (`/dashboard.xhtml`, `/pages/*`) sont protégées par `AuthFilter`.
  - Vérifier le rôle (`Role`) de l'utilisateur connecté (`SessionController`) avant toute action sensible.
  - Lors de l'implémentation de l'authentification (`UtilisateurService`), ne pas stocker ni comparer de nouveaux mots de passe en clair en production (utiliser un hachage sécurisé).
- **Séparation des tâches (SoD) :** ne jamais contourner la règle interdisant à un utilisateur de valider, approuver ou régler un document qu'il a lui-même créé.
- **Secrets :** aucun mot de passe, clé API ou identifiant réel dans le code source ou `persistence.xml`.

---

## 5. Clean Code & Qualité

- Méthodes courtes, responsabilité unique, retours anticipés (*early returns*), imbrication faible.
- Pas de duplication de logique (extraire des méthodes privées ou utilitaires).
- Zéro import inutilisé, zéro variable morte, zéro `System.out.println`.
- Préserver les commentaires et `TODO (<Prénom>)` des modules qui ne vous sont pas assignés.

---

## 6. Périmètre Équipe (`F01` à `F11`)

Ne modifiez que les fichiers de votre module (identifiés par `TODO (<VotrePrénom>)`) :

| Code | Fonctionnalité | Responsable | État |
| :--- | :--- | :--- | :--- |
| **F01** | Utilisateurs, rôles, services & authentification | **Habib** | À faire |
| **F02** | Seuils de validation & quotas de devis | **Habib** | À faire |
| **F03** | Référentiel Articles & Fournisseurs | **Habib** | À faire |
| **F04** | Demandes d'Achat (DA) & `NumeroGenerator` | **Cherif** | À faire |
| **F05** | Validation multi-niveaux (SoD) & Journal d'audit | **Lead Tech** | **Implémenté** |
| **F06** | Devis, quota min. & comparatif | **Didia** | À faire |
| **F07** | Bons de Commande (BC) & Export PDF (`PdfExportService`) | **Didia** | À faire |
| **F08** | Réceptions marchandises (totales/partielles) | **Ashley** | À faire |
| **F09** | Facturation & rapprochement 3 voies | **Ashley** | À faire |
| **F10** | Traitement des écarts & règlement | **Ashley** | À faire |
| **F11** | Tableau de bord par rôle | **Cherif** | À faire |

---

## 7. Validation avant Commit / Pull Request

1. Écrire des tests unitaires **JUnit 5 + Mockito** dans `src/test/java/` pour chaque nouveau `Service` métier.
2. Exécuter et vérifier :
   ```bash
   mvn clean test
   mvn clean package
   ```
3. Pour tester l'application complète avec WildFly 35 + PostgreSQL 16 :
   ```bash
   docker compose up --build
   ```

---

## 8. Skills Disponibles (`.agent/skills/`)

Tout assistant IA (Claude, Gemini, GPT/Codex, Copilot) doit consulter le `SKILL.md` correspondant à la tâche :

- **Implémenter une fonctionnalité (`F01`..`F11`) :** `.agent/skills/implement-erp-feature/SKILL.md`
- **Écrire des tests unitaires (`JUnit 5 + Mockito`) :** `.agent/skills/write-unit-tests/SKILL.md`
- **Revue de code & audit sécurité (OWASP / Jakarta EE) :** `.agent/skills/security-and-code-review/SKILL.md`
- **Vérifier Docker & déploiement WildFly 35 :** `.agent/skills/docker-and-deployment-check/SKILL.md`
- **Workflow Git & Pull Request :** `.agent/skills/git-pr-workflow/SKILL.md`
- **Design UI professionnel & moderne (JSF / PrimeFaces) :** `.agent/skills/modern-ui-design/SKILL.md`
