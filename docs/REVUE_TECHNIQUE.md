# Rapport de revue technique — MDD

Revue complète du code réalisée le **4 décembre 2026** (branche `etape7`), avant la livraison du MVP.

## 1. Périmètre et méthode

- **Code relu** : tout `back/src/main` (configuration, contrôleurs, services, repositories, entités, DTO, mappers, sécurité, erreurs), tout `front/src/app`, `styles.css`, la configuration (`application.properties`, `compose.yaml`, `.env.example`, `package.json`, `jest.config.js`) ; les tests ont été parcourus.
- **Référentiel** : spécifications fonctionnelles et contraintes techniques du client (`docsForContext/`), conventions du projet (`CLAUDE.md`), guide de sécurité Angular, recommandations OWASP pour l'authentification.
- **Vérifications outillées** : `./mvnw verify` (215 tests, JaCoCo), `npm run test:coverage` (142 tests), `npm run e2e` (11 tests), `npm run build`, compilation TypeScript stricte. Voir le [rapport de tests](RAPPORT_TESTS.md).
- **Démarche** : une première lecture a été faite par un agent de revue IA (lecture seule) ; chaque constat a ensuite été **vérifié dans le code** avant d'être retenu, puis classé.

**Verdict** : aucun défaut bloquant. Le MVP couvre toutes les fonctionnalités de la spécification et respecte les contraintes imposées. Il est livrable. Les points ci-dessous sont des améliorations.

---

## 2. Points forts

### Architecture
- **Séparation front / back stricte**, communication uniquement par une API REST sécurisée, dans un seul dépôt Git (contrainte client).
- **Couches nettes** côté back : contrôleur → interface de service → implémentation → repository → entité. Les contrôleurs ne dépendent que d'interfaces injectées par constructeur (principes **SOLID** : inversion des dépendances, responsabilité unique).
- **Entités jamais exposées** : DTO en records, mappers écrits à la main et sans logique, aucun mot de passe dans une réponse.
- **Modules Spring privilégiés** (Data JPA, Security, Validation, Docker Compose) plutôt que des bibliothèques tierces, conformément aux contraintes.

### Persistance
- Relations `LAZY` chargées par `@EntityGraph` : **pas de requêtes N+1** sur le fil, l'article ou le profil.
- `open-in-view=false` : aucune requête cachée pendant la sérialisation.
- Tri du fil stable (`createdAt` puis `id`) ; aucune requête quand l'utilisateur ne suit aucun thème.

### Sécurité
- JWT sans état ; **sujet = id utilisateur**, donc l'e-mail et le nom restent modifiables sans casser la session.
- **Connexion à temps constant** avec message unique : pas d'énumération des comptes.
- Prise en compte de la **limite de 72 octets de BCrypt**, souvent oubliée.
- Nom d'utilisateur sans `@` : la connexion « e-mail ou nom » ne peut pas être ambiguë.
- Auteur et date toujours fixés par le serveur (testé avec des champs parasites).
- Pas de CORS ouvert, en-têtes de sécurité par défaut conservés (testés), secrets hors du dépôt (`.env`).
- Front : aucun `[innerHTML]` ni `bypassSecurityTrust*`, token envoyé seulement à `/api/`.

### Gestion des erreurs
- Format unique **ProblemDetail (RFC 9457)** avec message en français, chemin et erreurs par champ.
- Erreurs internes de Spring MVC traduites **sans renvoyer la valeur soumise**.
- Journalisation cohérente : WARN pour les 4xx, ERROR avec la pile pour les 5xx.

### Front-end
- Angular moderne : standalone, **zoneless**, signals, `OnPush`, control flow `@if`/`@for`, intercepteur et gardes fonctionnels, routes en chargement différé.
- Pas de fuite d'abonnement (`takeUntilDestroyed`), pas de double envoi (boutons désactivés pendant les requêtes), requêtes obsolètes du fil annulées (`switchMap`).
- **Accessibilité** : lien d'évitement, focus visible, `aria-*` sur les icônes et les erreurs, `prefers-reduced-motion`, titres de page.
- Responsive sur tous les écrans, jetons de design centralisés.

### Qualité et tests
- **99,4 % des lignes** (back) et **100 %** (front) couvertes, sur trois niveaux : unitaire, contrôleur ou composant, intégration et E2E.
- Tests d'intégration sans Docker (H2 en mode MySQL) : ils se lancent partout en une commande.
- JavaDoc sur toutes les méthodes publiques des contrôleurs, services, mappers et de la sécurité ; API documentée dans Swagger.

---

## 3. Corrections faites pendant la revue

| # | Constat | Correction |
| --- | --- | --- |
| 1 | Le seuil de couverture de 70 % n'était vérifié par aucun outil. | Règle `jacoco:check` (lignes et branches ≥ 70 %) dans `pom.xml` ; `coverageThreshold` dans `jest.config.js`. |
| 2 | Journalisation d'erreur : le message brut de Jackson était écrit dans les logs. Pour un JSON mal formé, il peut contenir un fragment du corps (donc un mot de passe). | Seul le **type** de l'exception est journalisé (`GlobalExceptionHandler`). |
| 3 | `PostService` et `CommentService` utilisaient des constantes déclarées dans d'**autres implémentations** de service (couplage entre classes concrètes). | Fabriques `ResourceNotFoundException.topic()` / `.post()`. |
| 4 | Règle du nom d'utilisateur (regex, longueurs, messages) recopiée dans `RegisterRequest` et `UpdateProfileRequest`. | Classe `UsernameRules`, sur le modèle de `PasswordRules`. |
| 5 | Validateurs du formulaire d'inscription recopiés dans le formulaire de profil. | `USERNAME_VALIDATORS`, `EMAIL_VALIDATORS`, `PASSWORD_VALIDATORS` partagés dans `core/validators`. |
| 6 | `login.component.css` et `register.component.css` identiques ; `app.component.css` vide. | Styles du formulaire d'authentification déplacés dans `styles.css` (`.auth-form`), trois fichiers supprimés. |
| 7 | Couleurs écrites en dur dans trois feuilles de style. | Nouveaux jetons `--color-surface-hover`, `--color-avatar`, `--color-backdrop`. |
| 8 | Imports inutilisés dans quatre classes de test des contrôleurs. | Supprimés (aucun dans le code principal). |
| 9 | JavaDoc manquante : classes d'implémentation des services, repositories, constructeurs, filtre JWT, classe principale ; JSDoc manquante sur les méthodes des services HTTP du front. | Ajoutée. |
| 10 | Dépendance `@angular/animations` inutilisée. | Retirée de `package.json`. |
| 11 | `front/README.md` généré pour Angular 20 / Karma ; configuration de débogage VS Code pointant vers Karma. | README du front réécrit (Jest, Cypress, organisation) ; configuration de débogage Jest. |
| 12 | Finalisation : `javadoc -Xdoclint:all` signalait des constructeurs et méthodes de mappers sans phrase de description, des méthodes de repositories sans `@param` / `@return` et des constantes de `PasswordRules` / `UsernameRules` non commentées. | JavaDoc complétée (plus aucun avertissement hors constructeurs générés par Lombok). |
| 13 | Finalisation : JSDoc absente sur `LoginComponent`, `RegisterComponent`, la configuration et les routes, et sur les méthodes appelées par les templates. | JSDoc ajoutée. |
| 14 | Finalisation : lignes vides en double dans `PostService` et `TopicService` ; aucune règle d'indentation écrite pour le back. | Lignes supprimées ; `back/.editorconfig` (tabulations pour Java et XML). |

Après ces corrections : back, front et E2E de nouveau au vert, couverture inchangée (voir le [rapport de tests](RAPPORT_TESTS.md)).

---

## 4. Axes d'amélioration (constats restants)

Classés par priorité. Aucun ne bloque l'usage normal de l'application.

### Correction (mineurs)

| # | Constat | Scénario | Recommandation |
| --- | --- | --- | --- |
| C1 | `TopicService.subscribe` n'est idempotent qu'en séquentiel. | Deux abonnements simultanés au même thème (deux onglets) : le second viole la clé primaire de `subscriptions` → 409 au lieu de 204. Le front empêche le double clic. | Rattraper `DataIntegrityViolationException` dans le service, ou `INSERT IGNORE`. |
| C2 | Toute `DataIntegrityViolationException` devient un 409 « Cette valeur est déjà utilisée ». | Une violation `NOT NULL` ou de clé étrangère (bug serveur) serait présentée comme un conflit. | Ne répondre 409 que pour une violation d'unicité, 500 sinon. |
| C3 | La page article charge l'article une seule fois, à l'initialisation. | `/posts/abc` → message « paramètre invalide » au lieu de « Article introuvable » ; une navigation `/posts/1` → `/posts/2` sans passer par une autre page garderait l'ancien article (aucun lien de ce type aujourd'hui). | Dériver le chargement du signal `id` (`rxResource` ou `toObservable` + `switchMap`) et vérifier que l'id est un entier. |
| C4 | Collation MySQL `utf8mb4_unicode_ci` (insensible à la casse et aux accents) mais H2 sensible à la casse en test. | En dev, « Alice » se connecte aussi avec « alice » ; « jose » est refusé si « josé » existe. Comportement non couvert par les tests. | Normaliser l'e-mail en minuscules, documenter la règle et la tester sur MySQL (Testcontainers). |
| C5 | Hash factice de `AuthService` initialisé paresseusement, sans synchronisation. | Au pire deux calculs BCrypt au premier login concurrent : sans conséquence fonctionnelle. | Le calculer à la construction (adapter le test associé). |

### Sécurité (durcissement)

| # | Constat | Risque | Recommandation |
| --- | --- | --- | --- |
| S1 | Token en `localStorage` (choix imposé par la persistance entre sessions). | Lisible par un script en cas de faille XSS (aucune connue : Angular échappe tout). | Cookie `HttpOnly` + `SameSite`, ou token d'accès court avec refresh token ; ajouter une **Content-Security-Policy**. |
| S2 | Le mot de passe actuel n'est pas demandé pour modifier le profil. | Avec une session laissée ouverte, un tiers peut changer l'e-mail et le mot de passe, donc prendre le compte. | Exiger le mot de passe actuel pour changer l'e-mail ou le mot de passe. |
| S3 | Un changement de mot de passe ne révoque pas les tokens déjà émis (7 jours). | Un token volé reste valable. | Version de token en base comparée à un claim, ou durée plus courte avec refresh. |
| S4 | Aucune limitation du nombre de tentatives de connexion et d'inscription. | Force brute / credential stuffing (ralentis par BCrypt, pas empêchés). | Limiteur par IP et par identifiant (Bucket4j ou filtre dédié). |
| S5 | Swagger public et `spring.jpa.show-sql=true` dans la configuration principale. | Surface d'information et logs bruyants en production. | Profils Spring `dev` / `prod` : Swagger et `show-sql` seulement en `dev`. |

### Maintenabilité et exploitation

| # | Recommandation | Justification |
| --- | --- | --- |
| M1 | **Flyway** à la place de `ddl-auto=create`. | La base est aujourd'hui effacée à chaque démarrage : inacceptable dès les premiers vrais utilisateurs. Migrations versionnées et relues. |
| M2 | **Pagination** du fil et des commentaires (`Pageable` ou curseur sur `createdAt, id`) et extrait de l'article dans `PostDto`. | Le fil renvoie aujourd'hui tous les articles avec leur contenu complet (jusqu'à 10 000 caractères chacun). |
| M3 | **Intégration continue** (GitHub Actions) : `./mvnw verify`, `npm run test:coverage`, `npm run build`, puis Cypress sur `docker compose`. | La qualité ne dépendrait plus de commandes lancées à la main ; les seuils de couverture deviendraient bloquants pour chaque PR. |
| M4 | **Linter et formateur** : ESLint (`angular-eslint`) + Prettier, Checkstyle ou Spotless côté Java. | Détection automatique des imports inutilisés, de l'ordre des imports, du style. |
| M5 | **Testcontainers MySQL** pour les tests d'intégration. | Mêmes collation, verrous et dialecte qu'en production (voir C4). |
| M6 | **Déploiement** derrière un reverse proxy unique (Nginx) qui sert le build Angular et `/api`, avec HTTPS, HSTS et CSP. | Remplace le proxy de développement, garde une seule origine (toujours pas de CORS). |
| M7 | Piège du focus dans le tiroir mobile. | Aujourd'hui Tab peut sortir du tiroir ouvert vers la page derrière (Échap et retour du focus fonctionnent). |
| M8 | Logo définitif exporté de Figma. | `src/assets/logo.svg` est un tracé provisoire. |

---

## 5. Recommandations — plan proposé

| Échéance | Actions |
| --- | --- |
| **Avant la mise en production** | M1 (Flyway), S5 (profils), M6 (reverse proxy + HTTPS + CSP), S4 (limitation des tentatives), C2. |
| **Version suivante** | S2 et S3 (sécurité du compte), M2 (pagination), M3 (CI), C1, C3, C4 + M5. |
| **Au fil de l'eau** | M4 (linters), C5, M7, M8, puis les évolutions fonctionnelles (réinitialisation du mot de passe, édition / suppression d'articles, suppression du compte). |

---

## 6. Conformité aux contraintes du client

| Contrainte | Statut |
| --- | --- |
| Front et back séparés, API sécurisée | ✅ JWT, toutes les routes protégées sauf l'authentification |
| Principes SOLID | ✅ interfaces de service, injection par constructeur, responsabilités séparées |
| Spring Core (IoC / DI), modules Spring privilégiés | ✅ |
| Bonnes pratiques Angular et guide de sécurité Angular | ✅ |
| Un seul dépôt Git | ✅ |
| Toutes les fonctionnalités MVP (inscription, connexion e-mail ou nom, persistance de session, thèmes, abonnements, fil trié, articles, commentaires, profil) | ✅ couvertes par les tests E2E |
| Responsive mobile et desktop | ✅ (comparaison finale avec les maquettes Figma à faire à la main) |
