# FAQ utilisateur — MDD (Monde de Dév)

MDD est un réseau social pour développeurs : vous vous abonnez à des thèmes (JavaScript, Java, Python…), vous lisez les articles de ces thèmes dans votre fil d'actualité, vous publiez vos propres articles et vous les commentez.

**Sommaire** : [Compte et connexion](#compte-et-connexion) · [Thèmes et abonnements](#thèmes-et-abonnements) · [Fil d'actualité](#fil-dactualité) · [Articles et commentaires](#articles-et-commentaires) · [Profil](#profil) · [Messages d'erreur](#messages-derreur-courants) · [Installation (développeurs)](#problèmes-dinstallation-développeurs)

---

## Compte et connexion

### Comment créer un compte ?
Sur la page d'accueil, cliquez sur **S'inscrire**, puis renseignez une adresse e-mail, un nom d'utilisateur et un mot de passe. Vous êtes connecté dès la validation et arrivez sur votre fil d'actualité.

### Quelles sont les règles du mot de passe ?
Entre **8 et 64 caractères**, avec au moins **un chiffre, une minuscule, une majuscule et un caractère spécial** (par exemple `!`, `?`, `#`, `-`). Exemple valable : `Monde2Dev!`.

### Quelles sont les règles du nom d'utilisateur ?
Entre **3 et 50 caractères**, **sans espace ni « @ »**. Le « @ » est interdit pour qu'un nom d'utilisateur ne puisse jamais être confondu avec l'adresse e-mail d'un autre compte à la connexion.

### Comment me connecter ?
Cliquez sur **Se connecter**, puis saisissez **votre e-mail ou votre nom d'utilisateur** (au choix) et votre mot de passe.

### Dois-je me reconnecter à chaque visite ?
Non. La connexion est conservée même après la fermeture du navigateur, pendant **7 jours**. Passé ce délai, il faudra vous reconnecter.

### Comment me déconnecter ?
Cliquez sur **Se déconnecter** dans l'en-tête. Sur mobile, ouvrez d'abord le menu (icône ☰ en haut à droite).

### J'ai oublié mon mot de passe, que faire ?
La réinitialisation du mot de passe n'existe pas encore dans cette première version. Si vous êtes encore connecté sur un appareil, changez-le depuis votre **Profil**. Sinon, contactez l'équipe MDD.

### Puis-je supprimer mon compte ?
Pas depuis l'application dans cette version : contactez l'équipe MDD.

---

## Thèmes et abonnements

### Comment m'abonner à un thème ?
Ouvrez la page **Thèmes** depuis l'en-tête, puis cliquez sur **S'abonner** sous le thème choisi. Le bouton devient grisé et affiche **Déjà abonné**.

### Comment me désabonner ?
Depuis votre **Profil** : la liste de vos abonnements est en bas de la page, chaque thème a un bouton **Se désabonner**. Le désabonnement ne se fait pas depuis la page Thèmes.

### Puis-je proposer un nouveau thème ?
Non, la liste des thèmes est définie par l'équipe MDD.

---

## Fil d'actualité

### Que contient mon fil ?
Les articles de **tous les thèmes auxquels vous êtes abonné**, y compris les vôtres. C'est la première page affichée une fois connecté (lien **Articles** dans l'en-tête).

### Mon fil est vide, pourquoi ?
Vous n'êtes abonné à aucun thème, ou aucun article n'a encore été publié dans vos thèmes. Abonnez-vous depuis la page **Thèmes**.

### Comment changer l'ordre des articles ?
Cliquez sur **Trier par** en haut du fil : la flèche bascule entre « plus récents d'abord » (par défaut) et « plus anciens d'abord ».

---

## Articles et commentaires

### Comment publier un article ?
Depuis le fil, cliquez sur **Créer un article**, choisissez un thème, puis saisissez un titre (255 caractères maximum) et un contenu (10 000 caractères maximum). Cliquez sur **Créer**. L'auteur et la date sont ajoutés automatiquement.

### Puis-je publier dans un thème auquel je ne suis pas abonné ?
Oui. En revanche, l'article n'apparaîtra dans **votre** fil que si vous êtes abonné à ce thème.

### Comment commenter un article ?
Cliquez sur un article dans le fil pour l'ouvrir, écrivez votre commentaire en bas de la page (2 000 caractères maximum), puis cliquez sur le bouton d'envoi. Les commentaires s'affichent du plus ancien au plus récent.

### Puis-je modifier ou supprimer un article ou un commentaire ? Répondre à un commentaire ?
Non, pas dans cette première version.

### Puis-je mettre en forme mon texte (gras, liens, code) ?
Non : le texte est affiché tel quel, retours à la ligne compris. Tout code HTML saisi est affiché comme du texte, il n'est jamais interprété.

---

## Profil

### Comment modifier mon e-mail, mon nom d'utilisateur ou mon mot de passe ?
Ouvrez **Profil** dans l'en-tête, modifiez les champs, puis cliquez sur **Sauvegarder**. Laissez le champ mot de passe **vide** pour garder le mot de passe actuel. Vous restez connecté après la modification.

### Après avoir changé mon nom d'utilisateur, avec quoi me connecter ?
Avec le **nouveau** nom d'utilisateur, ou avec votre e-mail.

---

## Messages d'erreur courants

| Message affiché | Cause | Solution |
| --- | --- | --- |
| **Identifiant ou mot de passe incorrect** | L'e-mail / nom d'utilisateur n'existe pas, ou le mot de passe est faux (le message est volontairement le même dans les deux cas, pour ne pas révéler quels comptes existent). | Vérifiez la saisie (majuscules, verrouillage du clavier). |
| **Cet e-mail est déjà utilisé** / **Ce nom d'utilisateur est déjà utilisé** | Un autre compte les utilise déjà (à l'inscription ou en modifiant le profil). | Connectez-vous si c'est votre compte, sinon choisissez une autre valeur. |
| **Le mot de passe doit contenir au moins 8 caractères, dont un chiffre, une minuscule, une majuscule et un caractère spécial** | Mot de passe trop faible. | Voir [les règles du mot de passe](#quelles-sont-les-règles-du-mot-de-passe-). |
| **Le mot de passe ne doit pas dépasser 64 caractères** / **Le mot de passe est trop long** | Mot de passe trop long (beaucoup de caractères accentués comptent double). | Raccourcissez-le. |
| **Le nom d'utilisateur ne doit contenir ni espace ni @** | Caractère interdit. | Retirez les espaces et le « @ ». |
| **Session invalide, veuillez vous reconnecter** | Votre connexion a expiré ou votre compte n'existe plus. Vous êtes renvoyé vers la page de connexion. | Reconnectez-vous ; si le compte n'existe plus, inscrivez-vous de nouveau. |
| **Article introuvable** / **Thème introuvable** | Le lien pointe vers un article ou un thème qui n'existe pas. | Revenez au fil avec la flèche de retour. |
| **Le serveur est injoignable.** | L'application ne parvient pas à joindre le serveur (connexion internet coupée, serveur arrêté). | Vérifiez votre connexion et réessayez ; si le problème persiste, prévenez l'équipe MDD. |
| **Impossible de charger le fil d'actualité / les thèmes / le profil / l'article.** | Erreur temporaire du serveur. | Rechargez la page. |
| **Une erreur est survenue, veuillez réessayer.** | Erreur inattendue. | Réessayez ; si elle se répète, prévenez l'équipe MDD. |

---

## Problèmes d'installation (développeurs)

Pour faire tourner le projet en local (voir le [README](../README.md)).

| Symptôme | Cause probable | Solution |
| --- | --- | --- |
| L'API ne démarre pas : `Could not resolve placeholder 'JWT_SECRET'` (ou `DB_USERNAME`…) | Fichier `back/.env` absent, ou API lancée depuis un autre dossier. | `cp .env.example .env`, remplir les valeurs, lancer `./mvnw spring-boot:run` **depuis `back/`**. |
| L'API ne démarre pas : erreur Docker / `docker compose` | Docker n'est pas lancé, ou l'utilisateur n'a pas les droits. | Démarrer Docker et vérifier que `docker ps` fonctionne. |
| Port 3307 déjà utilisé | Un autre conteneur ou service l'occupe. | Libérer le port, ou changer le port publié dans `back/compose.yaml` et `DB_URL`. |
| Le conteneur MySQL refuse de démarrer avec `DB_USERNAME=root` | L'image MySQL interdit de recréer `root`. | Choisir un autre nom d'utilisateur. |
| `npm run start` refuse de démarrer : version de Node | Angular 22 exige Node ≥ 24.15 (ou ≥ 22.22.3). | `nvm use 24` puis relancer. |
| Le front affiche « Le serveur est injoignable. » | L'API n'est pas démarrée (le proxy `/api` vise `localhost:9000`). | Démarrer l'API **avant** le front. |
| `npm run e2e` : « Cypress binary is missing » | npm 11 ne lance plus les scripts d'installation. | `npx cypress install` une fois. |
| Mes comptes et articles ont disparu après un redémarrage de l'API | Comportement voulu pour le MVP : le schéma est recréé à chaque démarrage (`ddl-auto=create`). | Recréer un compte ; une migration Flyway est prévue après le MVP. |
| Je suis déconnecté juste après le redémarrage de l'API | Conséquence du point précédent : le compte du token n'existe plus (401). | Se réinscrire. |
