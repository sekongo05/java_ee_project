---
name: modern-ui-design
description: >-
  Règles et procédure pour concevoir ou améliorer des écrans JSF / PrimeFaces 14
  avec un design professionnel, cohérent et moderne sur NovaBuy (mini-erp-achats).
---

# Design UI Professionnel & Moderne (`NovaBuy`)

Utiliser ce skill lors de la création ou de l'amélioration d'écrans `.xhtml` ou de feuilles de style `.css`.

## 1. Identité visuelle & Système de Design (`app.css`)
- **Palette :** utiliser les variables CSS de `resources/css/app.css` (`--erp-primary: #1d4ed8`, `--erp-primary-dark: #1e3a8a`, `--erp-slate-900: #0f172a`, `--erp-bg: #f1f5f9`, `--erp-border: #e2e8f0`).
- **Logo :** `resources/images/novabuy-logo.svg` déjà intégré dans `layout.xhtml` et `login.xhtml`.
- **Template obligatoire :** toutes les pages privées doivent utiliser `<ui:composition template="/WEB-INF/templates/layout.xhtml">`.

## 2. Règles PrimeFaces 14 (JSF)
- **`p:panelGrid` :** si `layout="flex"` est utilisé, `columns` doit **impérativement** diviser 12 (`1, 2, 3, 4, 6, 12`) — jamais `5` ou `7`.
- **Tableaux (`p:dataTable`) :**
  - Toujours définir `emptyMessage="..."` clair en français.
  - Utiliser `p:tag` avec `severity` (`success`, `info`, `warning`, `danger`) pour les statuts.
  - Aligner les montants à droite ou en gras avec l'unité `FCFA`.
- **Boutons (`p:commandButton` / `p:button`) :**
  - Toujours associer une icône PrimeIcons (`pi pi-plus`, `pi pi-save`, `pi pi-check`, `pi pi-trash`, `pi pi-file-pdf`, `pi pi-eye`).
  - Utiliser `ui-button-danger` pour les actions destructives et `ui-button-success` pour les validations.
- **Sécurité XSS :** utiliser `h:outputText` / `#{...}` (ne jamais ajouter `escape="false"` sur des données utilisateur).

## 3. Vérification visuelle
1. Lancer `mvn clean test` (0 erreur).
2. Tester le rendu dans Docker (`docker compose up -d --build app`) et vérifier qu'aucune erreur Facelets/EL n'apparaît.
