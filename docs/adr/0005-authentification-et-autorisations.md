# ADR 0005 : authentification et autorisations

| Champ | Valeur |
|---|---|
| Statut | Accepted |
| Date | 2026-12-01, révisé le 2026-12-02 (accès par module, écran Administration) |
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
| Contrat | `core.security` | `CurrentUser` (compte, personne, nom, admin plateforme, un rôle par module), `CurrentUserProvider`, `ModuleRole`, `ModuleRoleCatalog`, les annotations `@RequiresModuleRole`, `@SharedRead` et `@PublicEndpoint`, l'intercepteur de la règle par défaut. Aucune dépendance à Spring Security ni à `identity` |
| Implémentation | `modules.identity` (propriétaire PANK4SS) | Comptes, connexion, sessions, CSRF, liens à usage unique, rôles par module, chaîne de sécurité, implémentation de `CurrentUserProvider` |
| Accès ouvert | `core.config.SecurityConfig` | Chaîne ouverte, sans session, de plus basse priorité : elle répond quand `identity` est absent ou désactivé |

### Détacher le système

| Moyen | Effet |
|---|---|
| `APP_IDENTITY_ENABLED=false` (`app.identity.enabled`) | Tous les beans d'`identity` portent `@IdentityEnabled` : ils ne sont pas créés. La chaîne ouverte du `core` répond, l'intercepteur ne vérifie rien (aucun `CurrentUserProvider`), `/api/auth/status` répond 404 et le frontend tourne sans connexion, avec tous les modules |
| Supprimer `modules/identity` et `frontend/src/app/auth` | Même effet ; rien d'autre ne dépend de ces dossiers (règle ArchUnit). Côté frontend, retirer `AuthProvider` de `main.jsx`, `RequireAuth` et `authRoutes` de `app/routes.jsx`, `UserMenu` et `AdminLink` du lanceur, `UserMenu` de la barre latérale ; l'écran Administration part avec `app/auth` |

Deux règles ArchUnit le garantissent : Spring Security n'est utilisé que par `identity` et la chaîne ouverte de `core.config` ; aucune classe hors d'`identity` ne dépend d'`identity`.

### Comptes

| Table | Contenu |
|---|---|
| `user_account` | `person_id` (unique, clé étrangère vers `person`), `email` (identifiant de connexion, unique, en minuscules), `credential_hash` (hash du mot de passe), `status` (`INVITED`, `ACTIVE`, `DISABLED`), `global_role` (`PLATFORM_ADMIN`, `MEMBER`), échecs, blocage, dernière connexion, mot de passe à changer, version |
| `account_token` | Lien à usage unique (`INVITATION`, `PASSWORD_RESET`) : seul le SHA-256 du jeton est stocké |
| `module_role_assignment` | `(person_id, module, role)`, une ligne au plus par personne et par module (`V8__identity_one_role_per_module.sql`) |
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
| Admin | `/api/identity/accounts/**` et `/api/identity/people/**` réservés aux `PLATFORM_ADMIN` (dont `GET /api/identity/people` pour l'écran Administration et `PUT /api/identity/people/{id}/module-roles/{module}` qui pose ou retire le rôle) ; `/api/identity/module-roles` lisible par tout utilisateur connecté |
| Erreurs | 401 et 403, sans redirection |

### Mots de passe

| Point | Choix |
|---|---|
| Hachage | BCrypt derrière le `DelegatingPasswordEncoder` de Spring Security : aucune dépendance de plus, et un algorithme plus fort pourra le remplacer sans migration (les hashes sont préfixés et mis à niveau à la connexion) |
| Règles | 12 à 128 caractères, pas de règle de composition, refus des mots de passe courants et de l'e-mail |
| Premier admin | Au démarrage, s'il n'existe aucun `PLATFORM_ADMIN` actif : la personne et le compte depuis `APP_ADMIN_EMAIL`, `APP_ADMIN_NAME`, `APP_ADMIN_PASSWORD`, mot de passe à changer à la première connexion |
| Démo | En profil `dev`, sur une base sans compte : un compte par personne de l'annuaire avec un e-mail, mot de passe `farm-demo-2026` ; la personne de `app.identity.demo-admin-email` (Wilfried) est admin plateforme. Les personnes de démo portent le prénom des contributeurs du projet, chacun sur son module (docs/SETUP.md) |

### Invitations et réinitialisation

| Cas | Avec e-mail (`APP_MAIL_ENABLED=true`) | Sans e-mail |
|---|---|---|
| Invitation | Un admin plateforme invite une personne depuis l'écran Administration ; elle reçoit un lien valable 48 heures | L'écran affiche le lien à transmettre |
| Mot de passe oublié | Lien valable 1 heure, même réponse 202 que l'adresse existe ou non | L'admin génère le lien depuis l'écran Administration |

Les liens pointent vers `APP_PUBLIC_URL`. L'envoi passe par `core.notification.NotificationService`.

### Autorisations : identité centrale, permissions par module

Modèle des plateformes internes d'entreprise (Odoo, SAP Fiori, Microsoft 365) : une seule connexion, et chacun ne voit que les modules qui lui sont attribués (moindre privilège). Pas d'inscription libre : un compte naît d'une invitation.

| Niveau | Où | Contenu |
|---|---|---|
| Rôle global | `identity` | `PLATFORM_ADMIN` (comptes et rôles ; ouvre tous les modules avec tous les droits) ou `MEMBER` |
| Rôle de module | Chaque module déclare un bean `ModuleRoleCatalog` dans son paquet `config` ; `identity` stocke qui le détient | **Un rôle au plus par personne et par module.** Les rôles d'un catalogue sont ordonnés et chacun dit s'il écrit (`writes`). Catalogue standard : `VIEWER` (lit), `EDITOR` (lit et écrit). sitesecurity : `USER` (lit selon ses permissions et ses zones), `ADMIN`. producttransformation (#118) : `VIEWER`, `OPERATOR` (lavage, séchage, conditionnement), `QC_INSPECTOR` (contrôle qualité), `AUDITOR` (conformité), `SUPERVISOR` (tout, dont lots, réception et équipements) ; l’opérateur d’un enregistrement est la personne connectée. visitormanagement (#117) : `GUIDE` (ses créneaux, leurs inscriptions et briefings), `RECEPTION` (opérations du jour), `MANAGER` (tout, dont personnel, programme, activités, événements) ; le guide est la fiche Personnel de la personne connectée |
| Règles sur les données | Dans chaque module | Par exemple les permissions par écran et les zones de sitesecurity, gérées par sitesecurity |

Règle par défaut, appliquée par `core.security.ModuleRoleInterceptor` à tout contrôleur d'un module qui a un catalogue (le module se lit dans le paquet `modules.<module>`) :

| Requête | Il faut |
|---|---|
| `@PublicEndpoint` sur la méthode | Personne : ouverte sans compte (la protection CSRF reste) |
| `@RequiresModuleRole` sur la méthode ou la classe | Un des rôles nommés (remplace la règle par défaut) |
| Lecture (GET, HEAD) marquée `@SharedRead`, ou d'un référentiel partagé (`sharedReads`) | Être connecté |
| Autre lecture | Un rôle du module |
| Écriture (POST, PUT, PATCH, DELETE) | Un rôle du module qui écrit |
| Admin plateforme | Toujours autorisé |

Les modules sont donc protégés sans annoter leurs routes, y compris une route ajoutée plus tard. `@SharedRead` marque les listes qu'un autre module affiche (au 2026-12-02 : `GET /api/plants/variety-references`, `GET /api/machinery/equipment`, `GET /api/water-supply/plants/rainfall`, `GET /api/product-transformation/batches`). Le référentiel `farm` a un catalogue `sharedReferential` : tout utilisateur connecté le lit, son `EDITOR` le modifie (écran Fermes de watersupply). L'annuaire `staff` n'a pas de catalogue : il ne s'écrit que par visitormanagement.

`@PublicEndpoint` ouvre une route sans compte : `identity` la laisse passer (elle repère la méthode du contrôleur, sans liste de chemins) et l'intercepteur ne vérifie aucun rôle. À garder rare et étroit : la route décide seule de ce qu'un anonyme peut écrire. Seule route au 2026-12-03 : `POST /api/visitor-management/feedback/on-site`, l'enquête tablette en fin de visite (canal `ON_SITE` forcé, lien visiteur ou enquête ignoré). Côté écran, un module peut exporter `publicRoutes` (page `/visit-survey`), montées hors de la connexion.

Un écran réservé à certains rôles d'un module se déclare deux fois, comme pour le backend : `roles` sur l'entrée du menu (masquée aux autres) et `RequireModuleRole` sur la route (un accès par URL affiche « Accès non autorisé »). Un 401 en cours de travail renvoie à la connexion avec « Votre session a expiré » ; un 403 affiche « Accès non autorisé » quel que soit l'écran.

sitesecurity lit l'identité de la plateforme par `PlatformSiteSecurityIdentityProvider`, bâti sur `CurrentUserProvider` (donc sans dépendre d'`identity`) : son rôle `USER` ou `ADMIN` vient de l'écran Administration ; les permissions par écran et les zones d'un `USER` restent dans ses tables d'opérateurs, refus par défaut sans elles.

Les rôles s'attribuent dans l'écran Administration de la plateforme (`/admin`), réservé aux admins plateforme : une liste par module, « Aucun accès » puis les rôles du catalogue.

### Frontend

| Élément | Choix |
|---|---|
| Contrat des modules | `shared/auth/useAccess(module)` : `canView`, `canEdit` (rôle qui écrit), `role`, `hasRole(role)`, `isPlatformAdmin` ; accès complet sans le module `identity`. `/api/me` donne `moduleAccess` : `{ machinery: { role, writes } }` |
| État | `app/auth/AuthProvider`, monté au-dessus du routeur dans `main.jsx`, lit `/api/auth/status` puis `/api/me` ; un 401 de l'API efface l'utilisateur |
| Pages | `/login`, `/accept-invitation`, `/reset-password`, `/change-password`, hors du shell, avec le sélecteur de langue ; textes en anglais, allemand et français (clé `auth` de `common.json`) |
| Garde | `RequireAuth` entoure le lanceur et les modules : vers `/login?next=...` sans session, vers `/change-password` avec un mot de passe temporaire. `RequireModuleAccess` entoure les routes de chaque module : sans rôle, une page « pas d'accès à ce module » |
| Lanceur | Seulement les modules attribués ; avec un seul module, l'utilisateur y entre directement ; sans module, un message dit qu'un admin donne les accès. La barre latérale suit la même règle |
| Utilisateur | Nom, rôle, écran Administration (admins plateforme), changement de mot de passe et déconnexion en bas de la barre latérale et dans l'en-tête du lanceur |
| Administration | Écran `/admin` (`app/auth/admin`), **page d'accueil d'un admin plateforme après la connexion** (sauf page demandée), avec une barre « Administration / Modules » ; depuis le lanceur, un bouton « Administration » écrit en toutes lettres. En haut, ce qui demande une action : comptes actifs, invitations en attente, personnes sans compte, comptes sans aucun module (chaque compteur filtre la liste). Puis la liste des personnes (état du compte, modules sous forme d'étiquettes, une action nommée par ligne : « Inviter », « Donner l'accès », « Gérer ») et un onglet « Accès par module ». Une fenêtre par personne en trois étapes : compte, rôle plateforme, modules (un rôle par module en un clic, enregistré aussitôt, dans l'ordre des clics). Bouton « Ajouter un utilisateur » : nom, e-mail, rôles, puis invitation, en une fois (`POST /api/identity/users`, crée la personne de l'annuaire si l'e-mail est inconnu). Le bouton « Accès » de l'écran Staff est retiré : l'administration ne dépend plus d'un module métier |

### Tests

Le profil de test désactive `identity` : les tests des modules appellent l'API en accès ouvert, comme sans le module. Les tests d'`identity` l'activent (`@TestPropertySource`) et vérifient la connexion, le blocage, le CSRF, les invitations, la réinitialisation, l'API d'admin, les rôles et la déconnexion d'un compte désactivé ; un test vérifie le mode détaché.

### Mise en œuvre

| Étape | Contenu | Qui | État |
|---|---|---|---|
| 1. Socle | Contrat, module `identity`, comptes, connexion, sessions, CSRF, liens, pages, garde, menu | Admin | Fait |
| 2. Rôles | Catalogues par module, annotation, `useAccess` | Admin | Fait |
| 3. Accès par module (révision du 2026-12-02) | Un rôle par module, rôles ordonnés, règle par défaut, `@SharedRead`, référentiel `farm`, lanceur filtré, garde par module, écran Administration, branchement de sitesecurity | Admin | Fait |
| 4. Finitions par module | Chaque propriétaire masque ses boutons d'écriture aux lecteurs (`useAccess(module).canEdit`) et marque `@SharedRead` une liste qu'un autre module viendrait à lire ; sitesecurity ajoute l'écran des permissions et des zones de ses utilisateurs | Chaque module, une PR chacun | À faire |

## Conséquences

| Type | Conséquence |
|---|---|
| Positive | Un seul système de comptes et une seule connexion pour tous les modules ; les modules ne manipulent ni mot de passe ni session |
| Positive | Moindre privilège par défaut : chacun ne voit et n'appelle que ses modules, sans annotation à poser module par module |
| Négative | Une liste lue par un autre module et oubliée dans `@SharedRead` répond 403 à un utilisateur qui n'a pas ce module : à marquer quand on ajoute un tel appel |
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
