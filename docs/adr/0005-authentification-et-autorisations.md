# ADR 0005 : authentification et autorisations

| Champ | Valeur |
|---|---|
| Statut | Accepted |
| Date | 2026-12-01 |
| Décisions liées | ADR 0003 (communication entre modules), ADR 0004 (référentiels partagés) |
| Discussion | PR #93 (2026-11-15) : « le système central fournit l'identité, chaque module définit et applique ses permissions » |

## Contexte

| Point | État avant cette décision |
|---|---|
| Accès | Aucune authentification : `core.config.SecurityConfig` ouvrait toutes les routes, sans session ni CSRF |
| Personnes | Une seule table `person` (module `staff`), administrée par l'écran Staff de visitormanagement |
| Rôles | Des rôles métier sans lien avec l'accès : `Role` des opérateurs de producttransformation, `StaffRole` de visitormanagement |
| sitesecurity | Garde ses rôles et ses zones derrière `SiteSecurityIdentityProvider`, qui attend une identité de la plateforme |
| Frontend | Une SPA servie sur la même origine que l'API par nginx ; tous les appels d'écriture passent par `shared/api/client.js` (axios) |
| Exploitation | Une seule instance backend, une base PostgreSQL, Docker Compose, petite équipe ; l'envoi d'e-mails est optionnel (`APP_MAIL_ENABLED`) |

Exigence supplémentaire : le système doit être **détachable**, c'est-à-dire qu'on doit pouvoir le désactiver ou le retirer sans toucher aux modules.

## Décision

L'identité est construite une seule fois, dans l'application, sans fournisseur externe. Les modules ne voient qu'un petit contrat du `core` ; un module partagé `identity` l'implémente. Chaque module décide de ce qu'un utilisateur peut faire chez lui.

### Trois couches

| Couche | Paquet | Contenu |
|---|---|---|
| Contrat | `core.security` | `CurrentUser` (compte, personne, nom, admin plateforme, rôles par module), `CurrentUserProvider`, `ModuleRole`, `ModuleRoleCatalog`, l'annotation `@RequiresModuleRole` et son intercepteur. Aucune dépendance à Spring Security ni à `identity` |
| Implémentation | `modules.identity` (propriétaire PANK4SS) | Comptes, connexion, sessions, CSRF, liens à usage unique, rôles par module, chaîne de sécurité, implémentation de `CurrentUserProvider` |
| Accès ouvert | `core.config.SecurityConfig` | Chaîne ouverte, sans session, de plus basse priorité : elle répond quand `identity` est absent ou désactivé |

### Détacher le système

| Moyen | Effet |
|---|---|
| `APP_IDENTITY_ENABLED=false` (`app.identity.enabled`) | Tous les beans d'`identity` portent `@IdentityEnabled` : ils ne sont pas créés. La chaîne ouverte du `core` répond, `@RequiresModuleRole` ne vérifie rien (aucun `CurrentUserProvider`), `/api/auth/status` répond 404 et le frontend tourne sans connexion |
| Supprimer `modules/identity` et `frontend/src/app/auth` | Même effet ; rien d'autre ne dépend de ces dossiers (règle ArchUnit). Côté frontend, retirer `AuthProvider` de `main.jsx`, `RequireAuth` et `authRoutes` de `app/routes.jsx`, `UserMenu` du lanceur et de la barre latérale, et le panneau d'accès de l'écran Staff |

Deux règles ArchUnit le garantissent : Spring Security n'est utilisé que par `identity` et la chaîne ouverte de `core.config` ; aucune classe hors d'`identity` ne dépend d'`identity`.

### Comptes

| Table | Contenu |
|---|---|
| `user_account` | `person_id` (unique, clé étrangère vers `person`), `email` (identifiant de connexion, unique, en minuscules), `credential_hash` (hash du mot de passe), `status` (`INVITED`, `ACTIVE`, `DISABLED`), `global_role` (`PLATFORM_ADMIN`, `MEMBER`), échecs, blocage, dernière connexion, mot de passe à changer, version |
| `account_token` | Lien à usage unique (`INVITATION`, `PASSWORD_RESET`) : seul le SHA-256 du jeton est stocké |
| `module_role_assignment` | `(person_id, module, role)` |
| `spring_session`, `spring_session_attributes` | Sessions serveur (schéma officiel de spring-session-jdbc 4.1) |

Migration : `V7__identity_accounts_and_roles.sql`. Un compte n'a ni nom ni téléphone : ils restent dans l'annuaire.

### Connexion et session

| Point | Choix |
|---|---|
| Connexion | `POST /api/auth/login` ; même réponse 401 que le compte existe ou non, soit verrouillé, invité ou désactivé ; un e-mail inconnu coûte aussi une vérification de hash |
| Blocage | 5 échecs consécutifs bloquent le compte 15 minutes |
| Session | Spring Session JDBC, 4 heures sans activité ; l'identifiant de session change à la connexion |
| Cookie | `SF_SESSION`, `HttpOnly`, `SameSite=Lax`, `Secure` avec `APP_SECURE_COOKIE=true` (derrière HTTPS) |
| CSRF | `csrf.spa()` : jeton dans le cookie `XSRF-TOKEN`, renvoyé par axios dans `X-XSRF-TOKEN` |
| Compte désactivé, rôle changé | Relus à chaque requête : un compte désactivé est déconnecté aussitôt |
| Routes ouvertes | `GET /api/auth/status`, connexion, acceptation d'invitation, demande et confirmation de réinitialisation, `/actuator/health` ; Swagger UI en profil `dev` (`app.identity.public-api-docs`) |
| Admin | `/api/identity/accounts/**` et `/api/identity/people/**` réservés aux `PLATFORM_ADMIN` ; `/api/identity/module-roles` lisible par tout utilisateur connecté |
| Erreurs | 401 et 403, sans redirection |

### Mots de passe

| Point | Choix |
|---|---|
| Hachage | BCrypt derrière le `DelegatingPasswordEncoder` de Spring Security : aucune dépendance de plus, et un algorithme plus fort pourra le remplacer sans migration (les hashes sont préfixés et mis à niveau à la connexion) |
| Règles | 12 à 128 caractères, pas de règle de composition, refus des mots de passe courants et de l'e-mail |
| Premier admin | Au démarrage, s'il n'existe aucun `PLATFORM_ADMIN` actif : la personne et le compte depuis `APP_ADMIN_EMAIL`, `APP_ADMIN_NAME`, `APP_ADMIN_PASSWORD`, mot de passe à changer à la première connexion |
| Démo | En profil `dev`, sur une base sans compte : un compte par personne de l'annuaire avec un e-mail, mot de passe `farm-demo-2026`, la première personne (ordre alphabétique) est admin plateforme |

### Invitations et réinitialisation

| Cas | Avec e-mail (`APP_MAIL_ENABLED=true`) | Sans e-mail |
|---|---|---|
| Invitation | Un admin plateforme invite une personne depuis l'écran Staff ; elle reçoit un lien valable 48 heures | Le panneau d'accès affiche le lien à transmettre |
| Mot de passe oublié | Lien valable 1 heure, même réponse 202 que l'adresse existe ou non | L'admin génère le lien depuis le panneau d'accès |

Les liens pointent vers `APP_PUBLIC_URL`. L'envoi passe par `core.notification.NotificationService`.

### Autorisations : identité centrale, permissions par module

| Niveau | Où | Contenu |
|---|---|---|
| Rôle global | `identity` | `PLATFORM_ADMIN` (comptes et rôles ; détient tous les rôles de module) ou `MEMBER` |
| Rôles de module | Chaque module déclare un bean `ModuleRoleCatalog` dans son paquet `config` ; `identity` stocke qui les détient | Aujourd'hui un rôle `EDITOR` par module (`ModuleRoleCatalog.editor(module)`) ; un module ajoute des rôles plus fins quand il en a besoin |
| Règles sur les données | Dans chaque module | Par exemple les zones attribuées par sitesecurity |

Règle : tout utilisateur connecté lit tous les modules ; écrire demande un rôle du module. Un module protège ses routes d'écriture avec `@RequiresModuleRole(module = "machinery")` (rôle `EDITOR` par défaut). Les rôles s'attribuent dans le panneau « Accès » de l'écran Staff : pas de nouvel écran ni de nouveau module dans la navigation.

### Frontend

| Élément | Choix |
|---|---|
| Contrat des modules | `shared/auth/useAccess(module)` : `canEdit`, `hasRole(role)`, `isPlatformAdmin` ; accès complet sans le module `identity` |
| État | `app/auth/AuthProvider`, monté au-dessus du routeur dans `main.jsx`, lit `/api/auth/status` puis `/api/me` ; un 401 de l'API efface l'utilisateur |
| Pages | `/login`, `/accept-invitation`, `/reset-password`, `/change-password`, hors du shell, avec le sélecteur de langue ; textes en anglais, allemand et français (clé `auth` de `common.json`) |
| Garde | `RequireAuth` entoure le lanceur et les modules : vers `/login?next=...` sans session, vers `/change-password` avec un mot de passe temporaire |
| Utilisateur | Nom, rôle, changement de mot de passe et déconnexion en bas de la barre latérale et dans l'en-tête du lanceur |
| Administration | Bouton « Accès » sur chaque ligne de l'écran Staff, pour les admins plateforme : compte, invitation, lien de réinitialisation, activation, rôle plateforme, rôles par module |

### Tests

Le profil de test désactive `identity` : les tests des modules appellent l'API en accès ouvert, comme sans le module. Les tests d'`identity` l'activent (`@TestPropertySource`) et vérifient la connexion, le blocage, le CSRF, les invitations, la réinitialisation, l'API d'admin, les rôles et la déconnexion d'un compte désactivé ; un test vérifie le mode détaché.

### Mise en œuvre

| Étape | Contenu | Qui | État |
|---|---|---|---|
| 1. Socle | Contrat, module `identity`, comptes, connexion, sessions, CSRF, liens, pages, garde, menu | Admin | Fait |
| 2. Rôles | Catalogues par module, panneau d'accès de l'écran Staff, annotation, `useAccess` | Admin | Fait |
| 3. Adoption | Chaque propriétaire protège ses routes d'écriture (`@RequiresModuleRole`) et masque ses boutons (`useAccess(module).canEdit`) ; sitesecurity branche `SiteSecurityIdentityProvider` sur `CurrentUserProvider` | Chaque module, une PR chacun | À faire |

## Conséquences

| Type | Conséquence |
|---|---|
| Positive | Un seul système de comptes et une seule connexion pour tous les modules ; les modules ne manipulent ni mot de passe ni session |
| Positive | Détachable par une propriété, ou en supprimant deux dossiers ; garanti par ArchUnit |
| Positive | Rien à faire tourner en plus : les sessions sont dans la base existante et survivent à un redémarrage |
| Positive | Le contrat `CurrentUser` ne dépend pas de la source d'identité : un fournisseur OIDC pourra remplacer `identity` sans toucher aux modules |
| Négative | La sécurité des comptes est notre code : elle est testée et doit être revue avec soin |
| Négative | Pas de double authentification ni de connexion unique avec d'autres outils tant qu'on ne passe pas à un fournisseur OIDC |
| Négative | Une démo publique exige un compte : le profil `dev` fournit des comptes de démo, à ne jamais utiliser hors démo |

## Alternatives considérées

| Alternative | Raison du rejet |
|---|---|
| Keycloak (OIDC) dans docker-compose | Double authentification, connexion unique et écran d'administration fournis, mais un service lourd de plus (environ 1 Go de mémoire) à exploiter. Reste possible plus tard derrière le même contrat |
| Jeton JWT stocké dans le navigateur | Exposé en cas de faille XSS et difficile à révoquer ; la session serveur suffit pour une SPA sur la même origine |
| Authentification dans chaque module | Plusieurs systèmes de comptes à réconcilier ; écarté le 2026-11-15 (PR #93) |
| Session en mémoire | Chaque redémarrage ou déploiement déconnecte tout le monde |
| Contrat dans `identity.api` | Les modules dépendraient d'`identity`, qui ne serait plus détachable ; le contrat va dans `core.security` |
| Argon2id | Meilleur que BCrypt, mais demande Bouncy Castle ; le `DelegatingPasswordEncoder` permet d'y passer plus tard sans migration |
