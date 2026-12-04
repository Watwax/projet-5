# Rapport de tests — MDD

Campagne exécutée le **4 décembre 2026** sur la branche `etape7`, après les corrections de la [revue technique](REVUE_TECHNIQUE.md).

## 1. Synthèse

| Niveau | Outil | Tests | Résultat | Couverture |
| --- | --- | ---: | --- | --- |
| Back : unitaires, contrôleurs, intégration | JUnit 6 + Mockito + MockMvc + H2 | **215** | ✅ 215 réussis, 0 échec | **99,4 %** des lignes, **97,4 %** des branches (JaCoCo) |
| Front : unitaires et composants | Jest 30 + jest-preset-angular | **142** (20 suites) | ✅ 142 réussis, 0 échec | **100 %** instructions, branches, fonctions et lignes |
| Bout en bout (front + API + MySQL) | Cypress 16 | **11** (4 specs) | ✅ 11 réussis, 0 échec | parcours utilisateur (pas de mesure de couverture) |

L'objectif de **70 % minimum** est dépassé sur les deux applications. Il est désormais **imposé par le build** :

- back : règle `jacoco:check` dans `pom.xml` (lignes et branches ≥ 70 %) : `./mvnw verify` échoue en dessous ;
- front : `coverageThreshold` dans `jest.config.js` (instructions, branches, fonctions, lignes ≥ 70 %) : `npm run test:coverage` échoue en dessous.

## 2. Outils

| Outil | Version | Rôle |
| --- | --- | --- |
| JUnit Jupiter | 6.1 | moteur de tests du back |
| Mockito | 5.24 | bouchons des dépendances (repositories, encodeur, service JWT) |
| Spring MockMvc (`@WebMvcTest`) | Spring Boot 4.2 | tests des contrôleurs : routes, validation, statuts, format ProblemDetail |
| `@SpringBootTest` + H2 2.5 (mode MySQL) | — | intégration complète (filtre JWT → contrôleur → service → JPA → base), sans Docker ni MySQL |
| JaCoCo | 0.8.16 | couverture du back, rapport HTML + contrôle du seuil |
| Jest | 30.5 | tests unitaires du front, sans navigateur, en mode zoneless |
| jest-preset-angular | 17.0 | compilation Angular pour Jest |
| Cypress | 16.4 | tests de bout en bout dans un vrai navigateur, contre la vraie API |

## 3. Stratégie

La pyramide classique : beaucoup de tests rapides et isolés, moins de tests d'intégration, quelques parcours E2E sur les flux sensibles.

### Back-end (`back/src/test`)

| Catégorie | Classes (nombre de tests) | Ce qui est vérifié |
| --- | --- | --- |
| Services (Mockito) | `AuthServiceTest` (13), `TopicServiceTest` (11), `PostServiceTest` (20), `CommentServiceTest` (3), `UserServiceTest` (10) | règles métier : unicité email / nom d'utilisateur (409), connexion par email **ou** nom d'utilisateur, abonnements idempotents, tri du fil, 404, mot de passe > 72 octets, utilisateur supprimé (401) |
| Mappers | `TopicMapperTest` (2), `PostMapperTest` (7), `CommentMapperTest` (4), `UserMapperTest` (5) | conversion entité → DTO, aucune donnée sensible exposée (pas de mot de passe) |
| Sécurité | `JwtServiceTest` (11) | génération, lecture, expiration, signature falsifiée, token mal formé |
| Validation | `PasswordRulesTest` (10) | règle du mot de passe (longueur, chiffre, minuscule, majuscule, caractère spécial, limite BCrypt) |
| Erreurs | `GlobalExceptionHandlerTest` (6) | traduction des exceptions en ProblemDetail (titres, `detail` en français, `instance`) |
| Contrôleurs (`@WebMvcTest`) | `AuthControllerTest` (25), `TopicControllerTest` (11), `PostControllerTest` (15), `CommentControllerTest` (10), `UserControllerTest` (19) | routes, codes HTTP, validation Bean Validation (400 + `errors`), 401 sans token |
| Intégration (`@SpringBootTest` + H2) | `AuthIntegrationTest` (12), `TopicFeedIntegrationTest` (5), `PostCommentIntegrationTest` (3), `UserProfileIntegrationTest` (6), `ErrorHandlingIntegrationTest` (6), `MddApiApplicationTests` (1) | chaîne complète avec un vrai token : inscription → connexion → abonnement → fil → article → commentaire → profil ; en-têtes de sécurité ; absence de CORS ; erreurs Spring MVC (JSON mal formé, 404, 405, 415) |

Les messages `ERROR … -> 500` / `-> 503` visibles dans la console pendant `./mvnw verify` sont **attendus** : ils proviennent des tests qui vérifient la réponse générique aux erreurs inattendues.

### Front-end (`front/src/app/**/*.spec.ts`)

| Catégorie | Specs | Ce qui est vérifié |
| --- | --- | --- |
| Services HTTP | `auth`, `topic`, `post`, `user` | URL, méthode, corps envoyés (`HttpTestingController`), stockage du token dans `localStorage` |
| Intercepteur et gardes | `jwt.interceptor`, `auth.guard` | ajout du header `Authorization`, déconnexion sur 401, redirections invité / connecté |
| Utilitaires | `api-error`, `password.validator` | message affiché pour chaque type d'erreur API, règle du mot de passe identique au back |
| Pages | `login`, `register`, `feed`, `topic-list`, `post-create`, `post-detail`, `profile`, `home` | formulaires (validation, soumission, erreurs affichées), tri du fil, bouton « Déjà abonné », désabonnement depuis le profil |
| Composants partagés | `main-layout`, `auth-layout`, `back-link`, `app` | menu burger et tiroir mobile (Échap, fond, navigation), déconnexion, liens accessibles |

Les dépendances (services, routeur) sont remplacées par des `jest.fn()`. Les modèles (interfaces TypeScript sans code), `app.config.ts` et `app.routes.ts` (configuration déclarative, couverte par les tests E2E) sont exclus de la mesure.

### Bout en bout (`front/cypress/e2e`)

| Spec | Parcours |
| --- | --- |
| `app.cy.ts` | page d'accueil publique, liens connexion / inscription |
| `auth.cy.ts` | inscription → déconnexion → connexion par email **et** par nom d'utilisateur ; email déjà utilisé ; même message pour un mauvais mot de passe |
| `navigation.cy.ts` | en-tête desktop ; menu burger et tiroir mobile ; déconnexion depuis le tiroir |
| `posts.cy.ts` | abonnement → création d'article → commentaire → article dans le fil ; désabonnement depuis le profil → fil vide ; modification du nom d'utilisateur sans perdre la session ; article inexistant |

Chaque test crée ses propres comptes (noms uniques) : les specs sont indépendantes et peuvent tourner sur une base non vide.

## 4. Résultats détaillés

### Back — JaCoCo, par package

| Package | Lignes | Branches |
| --- | --- | --- |
| `config` | 34 / 34 | — |
| `controller` | 28 / 28 | — |
| `dto.request` / `dto.response` | 12 / 12 | 2 / 2 |
| `exception` | 63 / 63 | 22 / 23 |
| `mapper` | 27 / 27 | 6 / 6 |
| `security` | 35 / 35 | 7 / 8 |
| `service` | 107 / 107 | 38 / 38 |
| `MddApiApplication` (méthode `main`) | 1 / 3 | — |
| **Total** | **307 / 309 (99,4 %)** | **75 / 77 (97,4 %)** |

Non couvert : la méthode `main` (exécutée seulement au vrai démarrage) et deux branches défensives : dans `JwtAuthenticationFilter`, le cas d'une authentification déjà présente dans le contexte de sécurité (aucun autre filtre n'en pose) ; dans `GlobalExceptionHandler`, une erreur de validation reçue hors requête HTTP servlet (impossible avec Spring MVC).

### Front — Jest

```
Statements   : 100% ( 384/384 )
Branches     : 100% ( 73/73 )
Functions    : 100% ( 79/79 )
Lines        : 100% ( 350/350 )
Test Suites: 20 passed, 20 total
Tests:       142 passed, 142 total
```

### E2E — Cypress

```
✔  app.cy.ts          1 test
✔  auth.cy.ts         3 tests
✔  navigation.cy.ts   3 tests
✔  posts.cy.ts        4 tests
✔  All specs passed!  11 / 11   (≈ 10 s)
```

## 5. Reproduire

| Partie | Commande (depuis le dossier indiqué) | Rapport |
| --- | --- | --- |
| Back | `back/` : `./mvnw verify` | `back/target/site/jacoco/index.html` |
| Front | `front/` : `npm run test:coverage` | `front/coverage/jest/index.html` |
| E2E | `front/` : `npm run e2e` (API **et** `npm run start` lancés) | console, captures en cas d'échec dans `front/cypress/screenshots` |

Les tests du back et de Jest ne demandent ni Docker, ni MySQL, ni fichier `.env`.

## 6. Tests manuels complémentaires

À vérifier à la main dans le navigateur, en complément des tests automatisés :

- [ ] chaque écran en desktop et en mobile (outil responsive du navigateur, largeur < 768 px), comparé aux maquettes ;
- [ ] navigation au clavier (lien d'évitement, focus visible, fermeture du tiroir avec Échap) ;
- [ ] persistance de la connexion après fermeture et réouverture du navigateur ;
- [ ] déconnexion automatique quand la base est réinitialisée (token valide d'un utilisateur disparu → 401 → retour à la connexion) ;
- [ ] Swagger UI : chaque endpoint appelé avec un token.

## 7. Limites

- Pas de test de charge ni de performance (hors périmètre MVP).
- Pas de couverture mesurée pour Cypress (l'instrumentation du code n'apporterait rien de plus que Jest à 100 %).
- Les tests d'intégration tournent sur H2 en mode MySQL, pas sur MySQL : une différence de dialecte resterait invisible (risque faible, aucune requête native). Testcontainers serait l'étape suivante.
