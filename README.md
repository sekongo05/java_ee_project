# Mini-ERP Achats & Fournisseurs — Cycle Procure-to-Pay (P2P)

Application Jakarta EE (JPA, EJB `@Stateless`, JSF / PrimeFaces, CDI, OpenPDF) implémentant le cycle complet d'achats en Franc CFA (FCFA) :
Demande d'Achat (DA) → Validation multi-niveaux → Devis & Comparatif → Bon de Commande (BC) + Export PDF → Réception → Facturation & Rapprochement 3 voies → Règlement & Audit.

## Stack Technique
- **Java** : JDK 21
- **Plateforme** : Jakarta EE 11 (WildFly 33+ / GlassFish 7+ / Payara 6+)
- **UI** : Jakarta Faces (JSF) + PrimeFaces 14 (Jakarta)
- **PDF** : OpenPDF
- **Base de données** : Datasource JTA `java:jboss/datasources/MiniErpAchatsDS` (à configurer sur le serveur d'application)

## Architecture en couches
- `config` : Sécurité, initialisation des données (`DataInitializer`), `MetierException`
- `entity` & `entity.enums` : Modèle relationnel JPA pur (montants en `BigDecimal`)
- `repository` : Accès exclusif aux données via `EntityManager`
- `dto` : Objets sérialisables transportés vers la couche JSF
- `transformer` : Conversion bidirectionnelle `Entity <-> DTO`
- `service` : EJB `@Stateless` portant la logique métier et les transitions d'états
- `controller` : Backing beans JSF (`@Named`, `@ViewScoped` / `@SessionScoped`)
- `audit` & `util` : Journalisation CDI `@Observes(AFTER_SUCCESS)`, génération de numéros, export PDF

## Build
```bash
mvn clean package
```

## Déploiement
1. Configurer la datasource JTA `java:jboss/datasources/MiniErpAchatsDS` dans votre serveur (ex. WildFly).
2. Avant le premier démarrage, définir la variable d'environnement `MINIERP_ADMIN_PASSWORD` avec un mot de passe d'au moins 12 caractères. L'application la lit uniquement pour créer le premier compte `admin@entreprise.local` et stocke son empreinte, jamais le mot de passe en clair. Ne mettez pas cette valeur dans Git.
3. Pour Docker Compose, créez un fichier `.env` local contenant `MINIERP_ADMIN_PASSWORD=<mot-de-passe-de-12-caracteres-ou-plus>` et `DB_PASSWORD=<mot-de-passe-de-base-de-donnees>`, puis lancez Compose. Le fichier `.env` est ignoré par Git.
4. Pour WildFly installé localement, définissez la variable `MINIERP_ADMIN_PASSWORD` dans l'environnement du processus WildFly avant son démarrage.
5. Déployer `target/mini-erp-achats.war`.
