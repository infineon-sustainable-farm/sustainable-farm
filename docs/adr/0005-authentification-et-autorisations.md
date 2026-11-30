# ADR 0005 : authentification et autorisations

| Champ | Valeur |
|---|---|
| Statut | Proposed |
| Date | 2026-11-29 |
| Décisions liées | ADR 0003 (communication entre modules), ADR 0004 (référentiels partagés) |
| Discussion | PR #93 (2026-11-15) : « le système central fournit l'identité, chaque module définit et applique ses permissions » |

## Contexte

| Point | État sur develop |
|---|---|
| Accès | Aucune authentification : `core.config.SecurityConfig` ouvre toutes les routes, sans session ni CSRF |
| Personnes | Une seule table `person` (module `staff`), administrée par l'écran Staff de visitormanagement |
| Rôles | Des rôles métier sans lien avec l'accès : `Role` des opérateurs de producttransformation, `StaffRole` de visitormanagement |
| sitesecurity | A retiré son système de comptes (#93) et garde ses rôles et ses zones derrière `SiteSecurityIdentityProvider`, qui attend une identité de la plateforme |
| « Qui a fait quoi » | En texte libre dans certains modules (`operatorName`, `inspectorId`), par id de personne dans d'autres (`performedByPersonId`, `inspectorPersonId`) |
| Frontend | Une SPA servie sur la même origine que l'API par nginx ; la plupart des appels passent par `shared/api/client.js` (axios), visitormanagement et un hook de machinery appellent `fetch` directement |
| Tests | 60 classes de test backend appellent l'API par MockMvc sans utilisateur |
| Exploitation | Une seule instance backend, une base PostgreSQL, Docker Compose, petite équipe ; l'envoi d'e-mails est optionnel (`APP_MAIL_ENABLED`) |

## Décision

L'identité est construite une seule fois pour la plateforme, dans l'application, sans fournisseur d'identité externe. Les modules ne voient qu'un contrat : qui est l'utilisateur courant. Chaque module décide ensuite de ce que cet utilisateur peut faire chez lui.

### Un module partagé `identity`

| Élément | Choix |
|---|---|
| Place | Nouveau module partagé `modules.identity`, propriétaire PANK4SS (admin), comme `farm`, `staff` et `notification`. Pas dans `core` : un compte référence une `person`, et `core` ne dépend d'aucun module (ADR 0003) |
| Sécurité HTTP | La `SecurityFilterChain` quitte `core.config` et passe dans `identity`. C'est la seule de l'application ; une règle ArchUnit interdit Spring Security (`org.springframework.security..`) hors de `identity` |
| Contrat public | `identity.api.CurrentUser` (`accountId`, `personId`, `fullName`, `globalRole`) et `identity.api.CurrentUserProvider` (`current()`, `require()`) : c'est tout ce qu'un module lit |

### Comptes

| Table | Colonnes principales |
|---|---|
| `user_account` | `person_id` (unique, clé étrangère vers `person` par `CrossModuleForeignKey`), `email` (identifiant de connexion, unique, en minuscules), `password_hash`, `status` (`INVITED`, `ACTIVE`, `DISABLED`), `global_role` (`PLATFORM_ADMIN`, `MEMBER`), `failed_attempts`, `locked_until`, `last_login_at`, `password_changed_at`, `must_change_password`, plus `BaseEntity` et `@Version` |
| `account_token` | `account_id`, `purpose` (`INVITATION`, `PASSWORD_RESET`), `token_hash` (SHA-256 du jeton, jamais le jeton en clair), `expires_at`, `used_at` |

Un compte appartient à une personne de l'annuaire : il n'y a ni nom ni téléphone dans `user_account`.

### Connexion et session

| Point | Choix |
|---|---|
| Connexion | `POST /api/auth/login` (e-mail, mot de passe), en JSON ; message d'erreur identique que le compte existe ou non |
| Session | Session serveur stockée en base par Spring Session JDBC (tables `SPRING_SESSION*` par migration) : elle survit à un redémarrage ou à un déploiement. Expiration après 4 heures d'inactivité |
| Cookie | `SF_SESSION`, `HttpOnly`, `SameSite=Lax`, `Secure` hors profil `dev` (propriété `app.security.secure-cookie`) |
| CSRF | Activé : jeton dans le cookie `XSRF-TOKEN`, renvoyé dans l'en-tête `X-XSRF-TOKEN`. axios le fait seul sur la même origine ; les appels `fetch` directs passent par `shared/api/client.js` |
| Limitation | 5 échecs consécutifs bloquent le compte 15 minutes ; nginx limite aussi `/api/auth/` par adresse IP |
| Autres routes | `POST /api/auth/logout`, `GET /api/me`, `POST /api/auth/password` (changement), `POST /api/auth/invitations/accept`, `POST /api/auth/password-reset` et `/password-reset/confirm` |
| Routes publiques | Les routes `/api/auth/` de connexion, d'invitation et de réinitialisation, et `/actuator/health`. Swagger UI seulement en profil `dev` |

### Mots de passe

| Point | Choix |
|---|---|
| Hachage | Argon2id (`Argon2PasswordEncoder`, paramètres Spring Security 5.8), derrière un `DelegatingPasswordEncoder` pour pouvoir changer d'algorithme plus tard. Ajoute la dépendance Bouncy Castle (`bcprov`) au `pom.xml` |
| Règles | 12 caractères minimum, 128 maximum, pas de règle de composition, refus des mots de passe les plus courants (liste embarquée) |
| Premier administrateur | Au démarrage, s'il n'existe aucun `PLATFORM_ADMIN`, l'application crée la personne et le compte depuis `APP_ADMIN_EMAIL`, `APP_ADMIN_NAME` et `APP_ADMIN_PASSWORD`, avec `must_change_password` |
| Démo | En profil `dev`, les données de démo créent un compte par personne de démo avec un mot de passe documenté dans `docs/SETUP.md`, jamais hors `dev` |

### Invitations et réinitialisation

| Cas | Avec e-mail (`APP_MAIL_ENABLED=true`) | Sans e-mail |
|---|---|---|
| Invitation | Un `PLATFORM_ADMIN` invite une personne de l'annuaire depuis l'écran Staff ; elle reçoit un lien valable 48 heures | L'écran Staff affiche le lien à transmettre |
| Mot de passe oublié | Lien valable 1 heure envoyé par e-mail ; même réponse que l'adresse existe ou non | Un `PLATFORM_ADMIN` génère le lien depuis l'écran Staff |

L'envoi passe par `core.notification.NotificationService`, déjà présent.

### Autorisations : identité centrale, permissions par module

| Niveau | Où | Contenu |
|---|---|---|
| Rôle global | `identity` | `PLATFORM_ADMIN` (comptes, attribution des rôles) ou `MEMBER` |
| Rôles de module | Catalogue déclaré par chaque module dans un bean (par exemple machinery : `MANAGER`, `OPERATOR`, `VIEWER`) ; attribution `(person, module, role)` stockée dans `identity` | Ce qu'un utilisateur peut faire dans un module |
| Règles fines sur les données | Dans chaque module | Par exemple les zones attribuées par sitesecurity |

Règle par défaut : tout utilisateur connecté lit tous les modules ; écrire demande un rôle du module. Un module protège ses routes d'écriture avec une annotation de `identity.api` (par exemple `@RequiresModuleRole(module = "machinery", role = "MANAGER")`). Les rôles s'attribuent dans une section « Accès » de l'écran Staff : pas de nouvel écran ni de nouveau module dans la navigation. `/api/me` renvoie les rôles ; le frontend s'en sert pour masquer ce qui est interdit, le backend reste seul juge.

### Frontend

| Élément | Choix |
|---|---|
| Pages | `/login`, `/accept-invitation`, `/reset-password`, hors du shell, avec le sélecteur de langue ; textes en anglais, allemand et français |
| État | Un `AuthProvider` dans `app/` lit `/api/me` ; une route protégée renvoie vers `/login?next=...` ; une réponse 401 de l'API fait de même |
| Utilisateur | Nom, changement de mot de passe et déconnexion en bas de la barre latérale et dans l'en-tête du lanceur |
| Droits | Hook `useAccess(module)` (étape 2) |

### Tests

Une configuration de test commune (`MockMvcBuilderCustomizer`) signe chaque requête MockMvc comme un utilisateur de test avec un jeton CSRF : les 60 classes existantes ne changent pas. Les tests d'`identity` la désactivent et vérifient la connexion, le blocage, le CSRF, les invitations et les refus.

### Mise en œuvre

| Étape | Contenu | Qui | Effet visible |
|---|---|---|---|
| 1. Socle | Module `identity`, comptes, connexion, session JDBC, CSRF, `/api/me`, premier admin, comptes de démo, invitations et réinitialisation, pages frontend, appels `fetch` migrés vers le client partagé, configuration de test | Admin | Il faut se connecter ; tout utilisateur connecté garde un accès complet |
| 2. Rôles | Catalogue par module, attribution dans l'écran Staff, annotation, rôles dans `/api/me`, `useAccess` | Admin | Les rôles existent, aucune route n'est encore restreinte |
| 3. Adoption | Chaque propriétaire déclare ses rôles et protège ses routes d'écriture ; sitesecurity branche `SiteSecurityIdentityProvider` sur `CurrentUserProvider` ; les champs « qui a fait quoi » prennent l'utilisateur courant | Chaque module, une PR chacun | Les écritures demandent un rôle |

## Conséquences

| Type | Conséquence |
|---|---|
| Positive | Un seul système de comptes et une seule connexion pour les neuf modules ; les modules ne manipulent jamais de mot de passe ni de session |
| Positive | Rien à faire tourner en plus : pas de service externe, la session est dans la base existante |
| Positive | Le contrat `CurrentUser` ne dépend pas de la source d'identité : passer plus tard à un fournisseur OIDC ne change que `identity` |
| Négative | La sécurité des comptes (hachage, blocage, jetons) est notre code : elle doit être testée et revue avec soin |
| Négative | Pas de double authentification ni de connexion unique avec d'autres outils tant qu'on ne passe pas à un fournisseur OIDC |
| Négative | Une démo publique exige un compte : le profil `dev` fournit des comptes de démo |

## Alternatives considérées

| Alternative | Raison du rejet |
|---|---|
| Keycloak (OIDC) dans docker-compose | Double authentification, connexion unique et écran d'administration fournis, mais un service lourd de plus (environ 1 Go de mémoire) à exploiter et à mettre à jour pour une petite équipe. Reste possible plus tard derrière le même contrat |
| Jeton JWT stocké dans le navigateur | Exposé en cas de faille XSS et difficile à révoquer ; la session serveur suffit pour une SPA servie sur la même origine |
| Authentification dans chaque module | Plusieurs systèmes de comptes à réconcilier et une connexion par module ; écarté le 2026-11-15 (PR #93) |
| Session en mémoire | Plus simple, mais chaque redémarrage ou déploiement déconnecte tout le monde |
| Comptes dans `core` | `core` ne dépend d'aucun module, or un compte référence `person` (`staff`) |
