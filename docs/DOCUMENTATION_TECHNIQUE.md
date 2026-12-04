# Documentation technique — MDD

Ce document décrit le fonctionnement interne de MDD. L'installation et le lancement sont dans le [README](../README.md) ; la justification des choix techniques est dans [`docsForContext/JustificationsDesChoix.docx`](../docsForContext/JustificationsDesChoix.docx).

**Sommaire** : [1. Vue d'ensemble](#1-vue-densemble) · [2. Back-end](#2-back-end) · [3. Modèle de données](#3-modèle-de-données) · [4. Sécurité](#4-sécurité) · [5. Gestion des erreurs](#5-gestion-des-erreurs) · [6. Front-end](#6-front-end) · [7. Configuration](#7-configuration) · [8. Conventions](#8-conventions-de-code) · [9. Git](#9-workflow-git)

---

## 1. Vue d'ensemble

```mermaid
flowchart LR
  B[Navigateur<br/>Angular 22] -- "/api/* + Bearer JWT" --> P[Proxy dev<br/>ng serve :4200]
  P --> A[API Spring Boot 4.2<br/>:9000]
  A -- JPA / Hibernate --> D[(MySQL 8.4<br/>Docker :3307)]
```

| | Back-end (`back/`) | Front-end (`front/`) |
| --- | --- | --- |
| Langage | Java 21 | TypeScript 6 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation) | Angular 22 (standalone, zoneless, signals) |
| Persistance | Hibernate 7, MySQL 8.4 (Docker Compose) | `localStorage` (token seulement) |
| Authentification | JWT HMAC-SHA (jjwt 0.13), sans état | intercepteur fonctionnel + gardes |
| Documentation API | springdoc-openapi (Swagger UI `/api/swagger`) | — |
| Tests | JUnit 6, Mockito, MockMvc, H2, JaCoCo | Jest 30, Cypress 16 |

Les deux applications sont indépendantes et ne communiquent que par l'API REST. En développement, le serveur Angular sert le front et redirige `/api` vers l'API : le navigateur ne voit qu'**une seule origine**, donc aucun CORS n'est nécessaire (et aucun n'est ouvert).

---

## 2. Back-end

### Couches

```
controller  →  service (interface IXxxService + XxxService)  →  repository (JpaRepository)  →  model (entités JPA)
     ↑                     ↓
 dto/request          mapper (@Component écrit à la main)  →  dto/response
```

| Package | Contenu | Règles |
| --- | --- | --- |
| `controller` | `AuthController`, `TopicController`, `PostController`, `CommentController`, `UserController` | dépendent de l'**interface** du service, injectée par constructeur ; `@Valid` sur les corps ; l'utilisateur courant est lu avec `@AuthenticationPrincipal Long userId` |
| `service` | `IAuthService`/`AuthService`, `ITopicService`/`TopicService`, `IPostService`/`PostService`, `ICommentService`/`CommentService`, `IUserService`/`UserService` | logique métier, `@Transactional` (`readOnly` pour les lectures), lèvent les exceptions métier |
| `repository` | `UserRepository`, `TopicRepository`, `PostRepository`, `CommentRepository` | Spring Data ; relations chargées par `@EntityGraph` (pas de requêtes N+1) |
| `model` | `User`, `Topic`, `Post`, `Comment` | entités Lombok (`@Getter/@Setter`, jamais `@Data`), jamais exposées par l'API |
| `dto/request` | records `RegisterRequest`, `LoginRequest`, `UpdateProfileRequest`, `CreatePostRequest`, `CreateCommentRequest` + règles partagées `PasswordRules`, `UsernameRules` | Bean Validation, messages en français |
| `dto/response` | records `AuthResponse`, `TopicDto`, `PostDto`, `PostDetailDto`, `CommentDto`, `UserProfileDto` | aucun mot de passe, aucune entité |
| `mapper` | `UserMapper`, `TopicMapper`, `PostMapper`, `CommentMapper` | conversions sans logique métier |
| `security` | `JwtService`, `JwtAuthenticationFilter` | voir [§ 4](#4-sécurité) |
| `exception` | exceptions métier + `GlobalExceptionHandler` | voir [§ 5](#5-gestion-des-erreurs) |
| `config` | `SecurityConfiguration`, `OpenApiConfiguration` | chaîne de sécurité, schéma Bearer pour Swagger |

### Endpoints

Tous les endpoints sont sous `/api` ; seuls `/api/auth/**` et la documentation Swagger sont publics. Le tableau détaillé (corps, réponses, erreurs) est dans le [README](../README.md#api-rest).

### Règles métier implémentées côté serveur

- **Connexion par e-mail ou nom d'utilisateur** : `findByEmailOrUsername(identifier, identifier)`. Le nom d'utilisateur ne peut pas contenir `@` : il ne peut donc jamais être égal à l'e-mail d'un autre compte.
- **Connexion à temps constant** : si l'identifiant est inconnu, le mot de passe est quand même comparé à un hash BCrypt factice ; le message d'erreur est identique dans tous les cas (pas d'énumération des comptes).
- **Limite BCrypt** : BCrypt refuse plus de 72 octets ; en plus de la limite de 64 caractères, le service vérifie la longueur en octets UTF-8 (`PasswordRules.fitsBcrypt`).
- **Auteur et date fixés par le serveur** : l'auteur vient du token, la date de `@CreationTimestamp` ; les champs envoyés par le client sont ignorés.
- **Abonnements idempotents** : s'abonner deux fois ou se désabonner d'un thème non suivi renvoie 204.
- **Fil** : articles des thèmes suivis, tri `createdAt` puis `id` (ordre stable), `desc` par défaut ; aucune requête si l'utilisateur ne suit aucun thème.
- **Unicité** : vérifiée avant l'écriture (409 avec un message précis) et garantie par les contraintes `UNIQUE` en base.

---

## 3. Modèle de données

```mermaid
erDiagram
  users ||--o{ posts : "écrit"
  users ||--o{ comments : "écrit"
  topics ||--o{ posts : "classe"
  posts ||--o{ comments : "reçoit"
  users }o--o{ topics : "subscriptions"

  users { bigint user_id PK
          varchar email UK
          varchar username UK
          varchar password "hash BCrypt" }
  topics { bigint topic_id PK
           varchar name UK
           text description }
  posts { bigint post_id PK
          varchar title
          text content
          datetime created_at
          bigint topic_id FK
          bigint author_id FK }
  comments { bigint comment_id PK
             text content
             datetime created_at
             bigint post_id FK
             bigint author_id FK }
```

- Le schéma est généré par Hibernate (`ddl-auto=create`) : **il est supprimé et recréé à chaque démarrage** (choix du MVP ; Flyway est prévu ensuite).
- `data.sql` insère les 8 thèmes (Java, Spring, Angular, JavaScript, TypeScript, Bases de données, DevOps, Sécurité). Aucune interface ne permet d'en créer.
- Les relations `ManyToOne` sont `LAZY` ; `spring.jpa.open-in-view=false` oblige à tout charger dans la transaction du service (via `@EntityGraph`).

---

## 4. Sécurité

### Authentification JWT

```mermaid
sequenceDiagram
  participant F as Front
  participant A as API
  F->>A: POST /api/auth/login {identifier, password}
  A-->>F: 200 {token}  (sujet = id utilisateur, expiration 7 j)
  F->>F: localStorage.setItem(token)
  F->>A: GET /api/posts  Authorization: Bearer <token>
  A->>A: JwtAuthenticationFilter : signature + expiration → principal = userId
  A-->>F: 200 [...]
```

- **Sujet du token = id de l'utilisateur** (pas l'e-mail ni le nom, qui sont modifiables) : modifier son profil ne casse pas la session.
- Clé HMAC en Base64 dans `.env` (`JWT_SECRET`, 32 octets minimum, refusée sinon au démarrage).
- Token invalide ou expiré → requête anonyme → **401** ProblemDetail sur toute route protégée.
- Token valide d'un utilisateur supprimé (par exemple après la réinitialisation de la base) → `UnknownUserException` → **401** → le front se déconnecte.
- La déconnexion est côté client (suppression du token) : l'API est sans état.

### Configuration Spring Security (`SecurityConfiguration`)

- Sans état (`STATELESS`), CSRF, Basic et formulaire de connexion désactivés (aucun cookie d'authentification).
- Publics : `/api/auth/**`, `/api/swagger`, `/api/swagger-ui/**`, `/api/openapi`, `/api/openapi/**`, `/error`. Tout le reste : authentifié.
- En-têtes par défaut de Spring Security conservés (`X-Content-Type-Options`, `X-Frame-Options: DENY`, `Cache-Control: no-store`…), vérifiés par un test d'intégration.
- Pas de CORS : une requête d'une autre origine ne reçoit aucun en-tête `Access-Control-Allow-Origin` (test d'intégration).
- Mots de passe hachés avec BCrypt.

### Côté front

- Pas de `[innerHTML]` ni de `bypassSecurityTrust*` : tout contenu utilisateur passe par l'interpolation Angular, qui échappe le HTML.
- Le token n'est ajouté qu'aux appels `/api/` (hors `/api/auth/`) : il ne fuit jamais vers un autre domaine.
- Validation identique au back (mot de passe, nom d'utilisateur, e-mail, longueurs), mais le back reste la seule référence.

---

## 5. Gestion des erreurs

Toutes les erreurs sont des **ProblemDetail (RFC 9457)**, `Content-Type: application/problem+json`, produites par un seul `@RestControllerAdvice` (`GlobalExceptionHandler`) :

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Données invalides",
  "instance": "/api/auth/register",
  "errors": { "password": "Le mot de passe doit contenir au moins 8 caractères, dont un chiffre, une minuscule, une majuscule et un caractère spécial" }
}
```

| Exception | Statut | Exemple de `detail` |
| --- | --- | --- |
| validation (`@Valid`) | 400 | « Données invalides » + `errors` par champ |
| `BadRequestException` | 400 | « Le tri doit valoir « asc » ou « desc » » |
| `InvalidCredentialsException` | 401 | « Identifiant ou mot de passe incorrect » |
| `UnknownUserException` | 401 | « Session invalide, veuillez vous reconnecter » |
| absence de token (point d'entrée Spring Security) | 401 | « Authentification requise » |
| `ResourceNotFoundException` | 404 | « Thème introuvable », « Article introuvable » |
| `ConflictException` | 409 | « Cet e-mail est déjà utilisé » |
| erreurs Spring MVC (JSON mal formé, id non numérique, route inconnue, 405, 415…) | 4xx | message français, **jamais la valeur envoyée** |
| toute autre exception | 500 | message générique, sans détail technique |

**Journalisation** : chaque 4xx est écrite en WARN (méthode, chemin, statut, message), chaque 5xx en ERROR avec la pile d'appels ; les créations d'articles et de commentaires, les abonnements / désabonnements et les modifications de profil sont écrits en INFO. Aucun mot de passe ni token n'est journalisé.

Côté front, `core/utils/api-error.ts` transforme la réponse en message : erreurs de champs s'il y en a, sinon `detail`, sinon un message générique ; « Le serveur est injoignable. » si l'API ne répond pas.

---

## 6. Front-end

### Démarrage et configuration

`main.ts` → `bootstrapApplication(AppComponent, appConfig)`, **sans zone.js** (détection de changements par signals). `app.config.ts` fournit le routeur (`withComponentInputBinding` : les paramètres de route deviennent des `input()`) et `HttpClient` avec l'intercepteur JWT.

### Routes (`app.routes.ts`, toutes en chargement différé, avec un `title`)

| Route | Page | Garde |
| --- | --- | --- |
| `/` | accueil public | `guestGuard` (connecté → `/feed`) |
| `/login`, `/register` | connexion, inscription | `guestGuard` |
| `/feed` | fil d'actualité (page d'accueil connecté) | `authGuard` |
| `/topics` | thèmes | `authGuard` |
| `/posts/new` | création d'article | `authGuard` |
| `/posts/:id` | article et commentaires | `authGuard` |
| `/me` | profil | `authGuard` |

Les pages connectées sont enfants de `MainLayoutComponent` (en-tête commun : liens en desktop, menu burger et tiroir en mobile).

### Briques transverses (`core/`)

| Élément | Rôle |
| --- | --- |
| `services/auth.service.ts` | inscription, connexion, déconnexion ; token dans `localStorage` ; un token expiré est oublié tout de suite |
| `services/topic`, `post`, `user` | un service HTTP par ressource, URL relatives `/api/...` |
| `interceptors/jwt.interceptor.ts` | ajoute `Authorization: Bearer` ; sur 401 (hors `/api/auth`), déconnecte et renvoie à la connexion |
| `guards/auth.guard.ts` | `authGuard` / `guestGuard` fonctionnels |
| `validators/password.validator.ts` | motifs et listes de validateurs partagés (mot de passe, nom d'utilisateur, e-mail) |
| `models/` | interfaces TypeScript, miroir des DTO de l'API |

### Composants

Composants standalone, `ChangeDetectionStrategy.OnPush`, état local en `signal()`, nouveau control flow (`@if`, `@for` avec `track`). Les abonnements longs sont fermés par `takeUntilDestroyed()` ; les boutons sont désactivés pendant une requête (pas de double envoi).

### Styles et accessibilité

Pas de bibliothèque UI. `src/styles.css` contient les **jetons de design** issus des maquettes (`--color-brand` #7451EB, `--color-primary` #7763C5, espacements, rayons, `--form-width`…) et les classes partagées (`.btn`, `.card`, `.card-grid`, `.form-field`, `.form-outlined`, `.auth-form`, `.icon-btn`, `.page-title`, `.skip-link`). Affichage mobile **sous 768 px**.

Accessibilité : lien « Aller au contenu », focus visible, `aria-label` sur les boutons-icônes, `aria-current` sur le lien actif, erreurs reliées aux champs (`aria-describedby`, `aria-invalid`), tiroir mobile fermé par Échap, `prefers-reduced-motion` respecté.

---

## 7. Configuration

| Fichier | Rôle |
| --- | --- |
| `back/.env` (non versionné, modèle `.env.example`) | `DB_USERNAME`, `DB_PASSWORD`, `DB_URL`, `JWT_SECRET`, `JWT_EXPIRATION_MS` |
| `back/compose.yaml` | conteneur MySQL 8.4, port 3307, démarré et arrêté avec l'API par `spring-boot-docker-compose` |
| `back/src/main/resources/application.properties` | port 9000, import du `.env`, JPA, JWT, chemins Swagger |
| `back/src/test/resources/application.properties` | H2 en mode MySQL, clé JWT de test, Docker Compose désactivé |
| `front/proxy.conf.json` | `/api` → `http://localhost:9000` |
| `front/jest.config.js` | preset Angular, exclusions et seuil de couverture (70 %) |
| `front/cypress.config.ts` | `baseUrl` `http://localhost:4200` |

---

## 8. Conventions de code

- **Back** : injection par constructeur (jamais `@Autowired` sur un champ) ; interface + implémentation `@Service` ; DTO en records ; mappers écrits à la main ; JavaDoc sur chaque méthode publique des contrôleurs, services, mappers et de la sécurité ; messages d'erreur en français ; indentation par tabulations (fixée par `back/.editorconfig`). La JavaDoc complète se génère avec `./mvnw javadoc:javadoc` (`target/reports/apidocs/index.html`) ; `javadoc -Xdoclint:all` ne signale aucun élément public non documenté.
- **Front** : composants standalone (sans écrire `standalone: true`), `inject()`, signals, intercepteurs et gardes fonctionnels, URL relatives `/api/...` ; JSDoc sur les classes, les méthodes appelées par les templates et les fonctions exportées ; indentation 2 espaces (`front/.editorconfig`).
- **Règles partagées** : toute règle de validation existe des deux côtés avec les mêmes valeurs (`PasswordRules` / `UsernameRules` ↔ `core/validators/password.validator.ts`).
- **Seuils de couverture** : 70 % minimum, vérifié par `./mvnw verify` (JaCoCo) et `npm run test:coverage` (Jest).

---

## 9. Workflow Git

| Branche | Rôle |
| --- | --- |
| `main` | version livrée : ne reçoit que des merges de `develop`, chaque livraison est taguée (`vX.Y.Z`) |
| `develop` | intégration des étapes terminées |
| `etapeN` | travail d'une étape du projet, mergée dans `develop` une fois terminée et testée |
| `release/X.Y.Z` | figée depuis `main` au moment d'une livraison (`release/1.0.0` pour le MVP), en même temps que le tag `vX.Y.Z` |

Messages de commit en français, à l'impératif ou au nominatif, préfixés par la partie concernée (`Front :`, `API … :`, `Tests :`, `Documentation …`).
