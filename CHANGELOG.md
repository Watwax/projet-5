# Journal des versions

Format inspiré de [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/), versions selon le [versionnage sémantique](https://semver.org/lang/fr/).

## [1.0.0] — MVP

Première version livrée de MDD (Monde de Dév).

### Fonctionnalités
- Inscription (e-mail, nom d'utilisateur, mot de passe robuste) et connexion par e-mail **ou** nom d'utilisateur ; session conservée entre les visites (7 jours) ; déconnexion.
- Liste des thèmes, abonnement depuis la page Thèmes (« Déjà abonné »), désabonnement depuis le profil.
- Fil d'actualité des thèmes suivis, trié du plus récent au plus ancien ou l'inverse.
- Création d'article (thème, titre, contenu) ; page article avec commentaires.
- Profil : consultation et modification de l'e-mail, du nom d'utilisateur et du mot de passe.
- Interface responsive (desktop et mobile, menu burger) d'après les maquettes, accessibilité de base.

### Technique
- API REST Spring Boot 4.2 (Java 21) sécurisée par JWT, erreurs ProblemDetail, documentation Swagger.
- Client Angular 22 standalone et zoneless.
- MySQL 8.4 dans Docker, démarré avec l'API.
- Tests : 215 (JUnit / Mockito / MockMvc / H2, 99,4 % des lignes), 142 (Jest, 100 %), 11 (Cypress E2E) ; seuil de 70 % vérifié par les builds.
- Documentation : README (installation, endpoints), documentation technique, rapport de tests, rapport de revue technique, FAQ utilisateur.

### Limites connues
Voir les axes d'amélioration du [rapport de revue technique](docs/REVUE_TECHNIQUE.md) ; notamment, la base est recréée à chaque démarrage de l'API (Flyway prévu).
