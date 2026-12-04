# MDD — client Angular

Client web de MDD : Angular 22 (composants standalone, zoneless, signals), TypeScript 6. Installation complète et lancement de l'ensemble (API + base) : voir le [README racine](../README.md).

## Prérequis

Node.js ≥ 24.15 (ou ≥ 22.22.3) et npm. Avec nvm : `nvm use 24`.

## Commandes

| Commande | Rôle |
| --- | --- |
| `npm install` puis `npx cypress install` | dépendances, puis binaire Cypress (npm 11 ne lance plus les scripts d'installation) |
| `npm run start` | serveur de développement sur <http://localhost:4200>, appels `/api` redirigés vers `http://localhost:9000` (`proxy.conf.json`) |
| `npm run build` | build de production dans `dist/mdd-client` |
| `npm test` | tests unitaires Jest |
| `npx jest src/app/features/feed` | tests d'un dossier ou d'un fichier |
| `npm run test:coverage` | Jest + couverture (`coverage/jest/index.html`), échoue sous 70 % |
| `npm run e2e` | tests Cypress sans interface (API **et** `npm run start` lancés) |
| `npm run cypress:open` | Cypress avec interface |

## Organisation

```
src/
  styles.css                 jetons de design (couleurs, espacements…) et classes partagées
  app/
    app.config.ts            routeur, HttpClient + intercepteur JWT
    app.routes.ts            routes (pages invitées / pages connectées, chargement différé)
    core/
      models/                interfaces miroir des DTO de l'API
      services/              appels HTTP : auth, topic, post, user
      interceptors/          ajout du token, déconnexion sur 401
      guards/                authGuard, guestGuard
      validators/            règles partagées (mot de passe, nom d'utilisateur, e-mail)
      utils/api-error.ts     erreur API → message pour l'utilisateur
    features/                une page par dossier : home, auth, feed, topics, posts, profile
    shared/components/       main-layout (en-tête connecté + menu mobile), back-link
cypress/e2e/                 parcours de bout en bout
```

Documentation technique détaillée : [`docs/DOCUMENTATION_TECHNIQUE.md`](../docs/DOCUMENTATION_TECHNIQUE.md).
