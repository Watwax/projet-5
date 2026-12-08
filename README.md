# MDD — Monde de Dév

Réseau social pour développeurs (MVP) : les utilisateurs s'abonnent à des thèmes de programmation, lisent un fil d'actualité, publient des articles et les commentent.

Le dépôt contient deux applications :

- [`back/`](./back/) : API REST Spring Boot 4.2 (Java 21, Spring Data JPA, Spring Security + JWT, MySQL) ;
- [`front/`](./front/) : client Angular 22 (composants standalone, signals).

## Documentation

| Document | Contenu |
| --- | --- |
| [Documentation technique](./docs/DOCUMENTATION_TECHNIQUE.md) | architecture, modèle de données, sécurité, erreurs, front-end, conventions, workflow Git |
| [Rapport de tests](./docs/RAPPORT_TESTS.md) | outils, stratégie, résultats et couverture |
| [Rapport de revue technique](./docs/REVUE_TECHNIQUE.md) | forces, axes d'amélioration, recommandations |
| [FAQ utilisateur](./docs/FAQ.md) | cas d'usage, erreurs courantes et solutions |
| [Justification des choix](./docs/JustificationsDesChoix.docx) | choix techniques argumentés (livrable) |
| Swagger UI (API lancée) | <http://localhost:9000/api/swagger> |
| JavaDoc du back-end | `cd back && ./mvnw javadoc:javadoc`, puis ouvrir `back/target/reports/apidocs/index.html` |

## Prérequis

- JDK 21 (Maven est fourni par le wrapper `./mvnw`, version 3.9) ;
- Node.js 24.15 ou plus récent (ou 22.22.3 et plus), avec npm ;
- Docker avec Docker Compose v2 (`docker compose`) : la base MySQL tourne dans un conteneur, rien à installer d'autre.

## Installation

### 1. Base de données

Rien à créer à la main : la base MySQL 8.4 est décrite dans [`back/compose.yaml`](./back/compose.yaml). Au lancement de l'API (`./mvnw spring-boot:run`), le module Spring Boot Docker Compose démarre le conteneur, attend qu'il soit prêt, y connecte l'API, puis l'arrête quand l'API s'arrête. Le premier lancement télécharge l'image (quelques minutes).

- La base `mdd` et son utilisateur sont créés à partir de `DB_USERNAME` / `DB_PASSWORD` du fichier `back/.env` (étape 2).
- Elle écoute sur le port **3307** de la machine, pour ne pas entrer en conflit avec un MySQL déjà installé sur 3306.
- Pour la démarrer seule (par exemple pour l'ouvrir avec un client SQL) : `cd back && docker compose up -d` ; pour tout supprimer, données comprises : `docker compose down -v`.

Les tables sont créées par Hibernate au démarrage de l'API, à partir des entités. Les thèmes sont insérés par [`back/src/main/resources/data.sql`](./back/src/main/resources/data.sql).

> Pour le MVP, `spring.jpa.hibernate.ddl-auto=create` : **la base est vidée et recréée à chaque démarrage de l'API.**

### 2. Configuration du back-end

Copiez le modèle de configuration et renseignez vos valeurs (le fichier `.env` n'est pas versionné) :

```bash
cd back
cp .env.example .env
openssl rand -base64 32   # à coller dans JWT_SECRET
```

| Variable | Description |
| --- | --- |
| `DB_USERNAME` / `DB_PASSWORD` | Utilisateur MySQL créé dans le conteneur (pas `root`) et son mot de passe |
| `DB_URL` | URL JDBC, utilisée seulement si le support Docker Compose est désactivé (par défaut `jdbc:mysql://localhost:3307/mdd`) |
| `JWT_SECRET` | Clé de signature des tokens, en Base64 (32 octets minimum) |
| `JWT_EXPIRATION_MS` | Durée de validité d'un token (par défaut 7 jours) |

### 3. Dépendances du front-end

```bash
cd front
npm install
npx cypress install   # télécharge le binaire Cypress (les scripts d'installation npm sont désactivés par défaut)
```

## Lancement

Dans deux terminaux :

```bash
cd back && ./mvnw spring-boot:run   # API sur http://localhost:9000
cd front && npm run start           # client sur http://localhost:4200
```

Le serveur de développement Angular redirige les appels `/api` vers l'API (fichier [`front/proxy.conf.json`](./front/proxy.conf.json)) : démarrez l'API avant le front.

Documentation interactive de l'API (Swagger UI) : <http://localhost:9000/api/swagger>.

## API REST

Toutes les routes sont préfixées par `/api`. Sauf `/api/auth/**`, elles exigent l'en-tête `Authorization: Bearer <token>` (token renvoyé par l'inscription ou la connexion). Les corps sont en JSON ; les erreurs sont au format **ProblemDetail** (RFC 9457), avec un `detail` en français et, pour les erreurs de validation, un objet `errors` par champ.

### Authentification (publique)

| Méthode et chemin | Corps de la requête | Réponse | Erreurs |
| --- | --- | --- | --- |
| `POST /api/auth/register` | `{ "email", "username", "password" }` | `201` `{ "token" }` | `400` champ invalide, `409` e-mail ou nom déjà utilisé |
| `POST /api/auth/login` | `{ "identifier", "password" }` (`identifier` = e-mail **ou** nom d'utilisateur) | `200` `{ "token" }` | `400` champ manquant, `401` identifiant ou mot de passe incorrect |

Règles de validation : e-mail valide (≤ 255 caractères) ; nom d'utilisateur de 3 à 50 caractères, sans espace ni `@` ; mot de passe de 8 à 64 caractères avec au moins un chiffre, une minuscule, une majuscule et un caractère spécial.

### Profil

| Méthode et chemin | Corps de la requête | Réponse | Erreurs |
| --- | --- | --- | --- |
| `GET /api/users/me` | — | `200` `{ "id", "email", "username", "subscriptions": [Topic] }` | `401` |
| `PUT /api/users/me` | `{ "email", "username", "password"? }` (`password` absent ou `null` : inchangé) | `200` profil mis à jour | `400`, `401`, `409` e-mail ou nom déjà utilisé |

### Thèmes et abonnements

| Méthode et chemin | Corps de la requête | Réponse | Erreurs |
| --- | --- | --- | --- |
| `GET /api/topics` | — | `200` `[{ "id", "name", "description", "subscribed" }]` | `401` |
| `POST /api/topics/{id}/subscription` | — | `204` (idempotent : aussi si déjà abonné) | `401`, `404` thème inconnu |
| `DELETE /api/topics/{id}/subscription` | — | `204` (idempotent : aussi si pas abonné) | `401`, `404` thème inconnu |

### Articles et commentaires

| Méthode et chemin | Corps de la requête | Réponse | Erreurs |
| --- | --- | --- | --- |
| `GET /api/posts?sort=desc\|asc` | — (`sort` facultatif, `desc` par défaut) | `200` fil : `[{ "id", "title", "content", "createdAt", "topicName", "authorUsername" }]` des thèmes suivis (vide sans abonnement) | `400` tri invalide, `401` |
| `POST /api/posts` | `{ "topicId", "title" (≤ 255), "content" (≤ 10 000) }` | `201` article créé (n'importe quel thème) | `400`, `401`, `404` thème inconnu |
| `GET /api/posts/{id}` | — | `200` article + `"comments": [{ "id", "content", "createdAt", "authorUsername" }]` (du plus ancien au plus récent) | `401`, `404` article inconnu |
| `POST /api/posts/{id}/comments` | `{ "content" (≤ 2 000) }` | `201` commentaire créé | `400`, `401`, `404` article inconnu |

L'auteur et la date des articles et commentaires sont fixés par le serveur (utilisateur du token, date courante) : ces champs ne sont jamais lus depuis la requête.

Exemple :

```bash
TOKEN=$(curl -s -X POST localhost:9000/api/auth/login -H 'Content-Type: application/json' \
  -d '{"identifier":"alice","password":"Monde2Dev!"}' | jq -r .token)
curl -s localhost:9000/api/posts?sort=asc -H "Authorization: Bearer $TOKEN"
```

## Tests

| Partie | Commande | Résultat (4 décembre 2026) | Rapport |
| --- | --- | --- | --- |
| Back (JUnit, Mockito, MockMvc, H2) | `cd back && ./mvnw verify` | 215 tests ✅ — 99,4 % lignes, 97,4 % branches | `back/target/site/jacoco/index.html` |
| Front, unitaires (Jest) | `cd front && npm test` ou `npm run test:coverage` | 142 tests ✅ — 100 % | `front/coverage/jest/index.html` |
| Front, E2E (Cypress) | `cd front && npm run e2e` (API et front démarrés) | 11 tests ✅ | console |

La couverture minimale de **70 %** est vérifiée par les builds : `./mvnw verify` et `npm run test:coverage` échouent en dessous. Les tests du back utilisent une base H2 en mémoire : ils ne nécessitent ni Docker, ni MySQL, ni fichier `.env` (Spring Boot ne démarre pas Docker Compose pendant les tests). Détails : [rapport de tests](./docs/RAPPORT_TESTS.md).

## Organisation du code

```
back/src/main/
├── java/com/openclassrooms/mddapi/
│   ├── MddApiApplication.java
│   ├── config/          # sécurité, OpenAPI
│   ├── controller/      # endpoints REST
│   ├── dto/
│   │   ├── request/     # corps de requête validés
│   │   └── response/    # réponses de l'API
│   ├── exception/       # exceptions métier + gestionnaire ProblemDetail
│   ├── mapper/          # entités → DTO (écrits à la main)
│   ├── model/           # entités JPA
│   ├── repository/      # Spring Data JPA
│   ├── security/        # filtre et service JWT
│   └── service/         # interfaces IXxxService + implémentations
└── resources/
    ├── application.properties
    └── data.sql         # thèmes initiaux

front/src/app/
├── app.component.ts
├── app.config.ts
├── app.routes.ts
├── core/
│   ├── guards/          # authGuard, guestGuard
│   ├── interceptors/    # ajout du token JWT
│   ├── models/          # interfaces calquées sur les DTO
│   ├── services/        # services HTTP
│   ├── utils/           # messages d'erreur de l'API
│   └── validators/      # règles des mots de passe, noms, e-mails
├── features/
│   ├── auth/
│   │   ├── components/auth-layout/
│   │   └── pages/       # login/, register/
│   ├── feed/pages/feed/
│   ├── home/pages/
│   ├── posts/pages/     # post-create/, post-detail/
│   ├── profile/pages/profile/
│   └── topics/pages/topic-list/
└── shared/components/
    ├── back-link/
    └── main-layout/     # en-tête connecté, menu burger
```

## Difficultés rencontrées

- **Versions très récentes** (Spring Boot 4, Angular 22) : les annotations de test de Spring Boot ont changé de package et les starters sont découpés par module ; Jest a dû être configuré en mode *zoneless* (`setupZonelessTestEnv`).
- **Limite de BCrypt** : au-delà de 72 octets, BCrypt lève une exception ; 64 caractères accentués peuvent dépasser cette limite. D'où la limite de 64 caractères **et** le contrôle en octets côté service.
- **Connexion par e-mail ou nom d'utilisateur** : il a fallu interdire `@` dans les noms d'utilisateur pour éviter qu'un nom égale l'e-mail d'un autre compte.
- **Conflit de port MySQL** avec une installation locale : le conteneur est publié sur le port 3307.
- **Base recréée à chaque démarrage** (`ddl-auto=create`) : un token resté dans le navigateur peut viser un utilisateur disparu ; l'API répond 401 et le front se déconnecte.
