# Trello perso

Gestion de tâches collaborative en temps réel : workspaces > boards > colonnes > cartes.
Périmètre (V1 et V2) : `docs/cahier-des-charges.md`, à lire avant de concevoir une fonctionnalité. Ne rien coder de la V2 sans demande explicite.

Ce fichier décrit la cible. Le code peut être en retard ou en avance : lis l'existant avant de modifier, et signale tout écart au lieu de le corriger en silence.

## Stack
- `backend/` : Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, PostgreSQL 16, WebSocket STOMP, Lombok
- `frontend/` : Angular 22, NgRx 21, Material + CDK, `@stomp/stompjs`, Vitest (ni Karma ni Jest)
- Boot 4 n'est pas Boot 3 : starters modularisés (`spring-boot-starter-webmvc` remplace `-web`), modules de test séparés, Jackson 3. Vérifie les API avant de reprendre un exemple écrit pour Boot 3.

## Commandes
- Base : `docker compose up -d` à la racine (nécessite `.env`, modèle dans `.env.example`)
- Backend, depuis `backend/` : `./mvnw spring-boot:run`, `./mvnw clean verify` (Postgres doit tourner)
- Frontend, depuis `frontend/` : `npm ci`, `npm start`, `npm test -- --watch=false`, `npm run build`
- `frontend/.npmrc` active `legacy-peer-deps` (NgRx 21 avec Angular 22) : ne pas le retirer

## Architecture backend
Package racine `com.taskmanager` :

| Package | Contenu |
|---|---|
| `entity` | Entités JPA et enums |
| `repository` | Interfaces `JpaRepository` |
| `dto.<domaine>` | DTO par domaine : `dto.auth`, `dto.user`, `dto.board`... |
| `mapper` | Conversion entité <-> DTO |
| `service` | Règles métier, transactions, contrôle des droits |
| `controller` | HTTP uniquement : `@Valid`, appel du service, code de retour |
| `security` | `SecurityConfig`, tokens |
| `exception` | Exceptions métier et `@RestControllerAdvice` |

- Controller -> Service -> Repository, sans raccourci. Injection par constructeur (`@RequiredArgsConstructor`).
- Le dossier d'un fichier correspond toujours à son `package`.

## Modèle de données

```
User 1--n WorkspaceMembership n--1 Workspace 1--n Board 1--n TaskColumn 1--n Card
```

`WorkspaceMembership` est une entité, pas un `@ManyToMany`, car elle porte le rôle. Un utilisateur peut être ADMIN d'un workspace et MEMBER d'un autre.

### Règles communes à toutes les entités
- `@Entity @Getter @Setter @NoArgsConstructor`. Jamais `@Data` : son `toString`/`equals`/`hashCode` parcourt les relations LAZY et peut boucler.
- Classes, jamais des `record` : Hibernate a besoin d'un constructeur vide et de champs modifiables.
- `id` : `Long`, `GenerationType.IDENTITY`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false)` avec `@JoinColumn(name = "xxx_id", nullable = false)`. Le défaut EAGER provoque des chargements en cascade.
- `@OneToMany(mappedBy = "...")` initialisé avec `new ArrayList<>()`, sinon la liste vaut `null` sur une entité neuve.
- Enums en `@Enumerated(EnumType.STRING)`, jamais `ORDINAL`
- Dates : `createdAt` (`@CreationTimestamp`, colonne `created_at`) et `updatedAt` (`@UpdateTimestamp`, colonne `modified_at`), en `LocalDateTime`
- Toute contrainte garantie en Java l'est aussi en base (`nullable`, `unique`).

### Entités
`id` est partout. « Dates » = `createdAt` + `updatedAt`.

**User** (table `users`, car `user` est réservé en PostgreSQL), implémente `UserDetails`
- `username` : String, non null, unique
- `email` : String, non null, unique
- `firstName`, `lastName` : String, non null
- `password` : String, non null, hash BCrypt
- `enabled` : boolean, `true` par défaut
- `memberships` : `List<WorkspaceMembership>`, `mappedBy = "user"`
- Dates
- `getAuthorities()` renvoie une liste vide : les rôles sont par workspace, pas globaux. `getUsername()` et `isEnabled()` sont redéfinis explicitement.

**Workspace**
- `name` : String, non null
- `description` : String, facultatif
- `boards` : `List<Board>`, `mappedBy = "workspace"`, `cascade = CascadeType.REMOVE`
- `memberships` : `List<WorkspaceMembership>`, `mappedBy = "workspace"`, `cascade = CascadeType.REMOVE`
- Dates
- Supprimer un workspace supprime ses boards (et transitivement colonnes/cartes) et ses memberships, via ce `cascade`. Pas d'`orphanRemoval` : un déplacement se fait toujours par réaffectation du parent (`setTaskColumn(...)`), jamais en retirant un élément d'une collection parent en mémoire.

**WorkspaceMembership**
- `workspace` : ManyToOne, `workspace_id`
- `user` : ManyToOne, `user_id`
- `role` : `WorkspaceRole`, non null
- Contrainte unique sur (`user_id`, `workspace_id`) : pas de double adhésion
- Pas de dates

**Board**
- `name` : String, non null
- `workspace` : ManyToOne, `workspace_id`
- `columns` : `List<TaskColumn>`, `mappedBy = "board"`, `cascade = CascadeType.REMOVE`, `@OrderBy("position ASC")`
- Dates

**TaskColumn** (nommée ainsi pour éviter la confusion avec `@Column`)
- `name` : String, non null
- `position` : Integer, non null. Espacées par 1000 (1000, 2000, 3000...) pour permettre l'insertion sans renumérotation systématique — détail dans « Positions, renumérotation et concurrence »
- `board` : ManyToOne, `board_id`
- `cards` : `List<Card>`, `mappedBy = "taskColumn"`, `cascade = CascadeType.REMOVE`, `@OrderBy("position ASC")`
- `version` : Long, `@Version`
- Dates

**Card**
- `name` : String, non null (le champ s'appelle `name`, pas `title`)
- `description` : `@Column(columnDefinition = "TEXT")`, sinon limitée à 255 caractères
- `position` : Integer, non null. Même logique d'espacement que `TaskColumn.position`
- `priority` : `CustomPriority`, facultatif
- `taskColumn` : ManyToOne, `task_column_id`
- `version` : Long, `@Version`
- Dates

**RefreshToken** (à créer)
- `user` : ManyToOne, `user_id`
- `tokenHash` : String, non null, unique, SHA-256 du token. Le token en clair n'est jamais stocké.
- `familyId` : UUID, non null
- `expiresAt` : non null ; `revokedAt` : null tant que le token est valide ; `createdAt`

**Enums**
- `WorkspaceRole` : `OWNER, ADMIN, MEMBER`. OWNER évite un workspace sans administrateur. **L'ordre de déclaration est porteur de sens** : les droits s'implémentent par comparaison d'`ordinal()` (plus l'ordinal est petit, plus le rôle est puissant) — voir « Droits ». Un futur ajout de rôle doit respecter cet ordre ou revoir la comparaison.
- `CustomPriority` : `CRITICAL, HIGH, MEDIUM, LOW`

### Repositories
Naviguer par l'id de la relation : `findByWorkspaceId(Long)`, jamais `findByWorkspace(Long)`, qui échoue car la propriété est de type `Workspace`.
- `UserRepository` : `findByUsername`, `existsByUsername`, `existsByEmail`
- `WorkspaceMembershipRepository` : `findByUserId`, `findByUserIdAndWorkspaceId`, `findByWorkspaceId`, `findByUserIdFetchWorkspace` (jointure sur `workspace`, pour lister les workspaces d'un utilisateur sans N+1)
- `BoardRepository` : `findByWorkspaceId`, `findWorkspaceIdById` (projection pour le contrôle des droits), `findByIdForUpdate` (`@Lock(PESSIMISTIC_WRITE)`, avant de créer/déplacer une colonne), `findByIdFetchColumns` (`LEFT JOIN FETCH columns`, une seule collection — voir « Positions, renumérotation et concurrence » pour pourquoi jamais deux `JOIN FETCH` de collections dans la même requête)
- `TaskColumnRepository` : `findByBoardIdOrderByPosition`, `findWorkspaceIdById`, `findByIdForUpdate` (`@Lock(PESSIMISTIC_WRITE)`, avant de créer/déplacer une carte), `updatePosition` (`@Modifying(clearAutomatically = true)`, ne touche que `position`, jamais `version`)
- `CardRepository` : `findByTaskColumnIdOrderByPosition`, `findByTaskColumnIdInOrderByPosition` (plusieurs colonnes à la fois, pour le détail d'un board), `findWorkspaceIdById`, `updatePosition` (`@Modifying(clearAutomatically = true)`)
- `RefreshTokenRepository` : `findByTokenHash`, plus la révocation d'une famille

### Schéma
`ddl-auto=update` ne modifie pas les colonnes existantes. Après un changement de contrainte ou de type, il faut une base vide : `docker compose down -v` puis `up -d`. Cette commande efface les données : demande avant de la lancer.

## Concurrence : règle centrale du projet
`@Version` ne suffit pas : si le service relit la carte puis la modifie, il compare la dernière version à elle-même. Le client doit renvoyer la version qu'il a affichée.
1. Le DTO de réponse contient `version`.
2. Toute requête de modification ou de déplacement contient `version`.
3. Le service la compare à celle de l'entité ; si elle diffère, 409.
4. `ObjectOptimisticLockingFailureException` (requêtes simultanées) donne aussi 409.
5. Après modification, faire un `flush` avant de mapper : sinon le DTO contient l'ancienne version et la modification suivante du client échoue en 409.

## Positions, renumérotation et concurrence
Positions espacées de 1000 (1000, 2000, 3000...) pour `TaskColumn` (dans un board) et `Card` (dans une colonne).

**Calcul d'une position d'insertion** (composant `PositionAllocator`, partagé entre colonnes et cartes — il ne connaît que des `Long`, jamais `TaskColumn` ni `Card`) :
- Milieu entier entre la position précédente et la position suivante.
- Dernière position + 1000 en fin de liste.
- Position du premier / 2 en début de liste (voisin virtuel à gauche = 0).
- Si l'écart est ≤ 1 (plus de place), renumérotation de toute la liste concernée en une seule passe (`1000, 2000, 3000...`) via une requête `@Modifying(clearAutomatically = true)` qui ne touche que `position` — jamais le dirty-checking JPA, donc jamais d'incrément de `version` sur les éléments non déplacés. Après cette renumérotation, **toujours relire la liste depuis la base** avant de calculer la position finale et de construire la réponse (le contexte de persistance n'est pas à jour après un bulk update).
- `clearAutomatically = true` détache **tout** le contexte de persistance, pas seulement les entités renumérotées : si l'élément déplacé lui-même avait été chargé avant l'appel de renumérotation, il faut aussi le **recharger** après, sinon le `setPosition` qui suit porte sur une entité devenue non gérée et le flush ne persiste rien (silencieux : la requête répond 200 avec l'ancienne position).
- Avant de chercher le voisin suivant, **exclure l'élément déplacé de la liste lue** (sinon un réordonnancement dans la même liste fausse le calcul).

**Concurrence sur création/déplacement** : verrou `PESSIMISTIC_WRITE` posé sur l'entité **parente**, jamais sur les lignes enfants — `TaskColumn` pour créer ou déplacer une carte, `Board` pour créer ou déplacer une colonne. Puis seulement, lecture de la liste des enfants (requête ordonnée simple, sans hint de verrou : toute écriture sur les enfants passe par ce verrou préalable sur le parent). Ce verrou couvre aussi le cas d'une liste cible vide, ce qu'un verrou posé sur les lignes enfants ne couvrirait pas.

**`GET /api/boards/{id}`** : deux requêtes, jamais un double `LEFT JOIN FETCH` imbriqué (`Board.columns` puis `TaskColumn.cards`), qui lèverait `MultipleBagFetchException` (deux collections de type `List` simple ne peuvent pas être fetch-join dans la même requête). `BoardRepository.findByIdFetchColumns` récupère le board et ses colonnes (tri garanti par `@OrderBy`), puis `CardRepository.findByTaskColumnIdInOrderByPosition` récupère toutes les cartes de ces colonnes en une seule requête ; les cartes sont regroupées par colonne en mémoire pour construire la réponse.

## DTO et mappers
- Jamais d'entité dans l'API, ni en entrée (mass assignment) ni en sortie (fuite du hash, boucles JSON).
- **Classes Lombok, pas de `record`** : choix assumé, ne pas mélanger les deux styles. Un fichier par DTO, suffixe `Dto` (casse exacte).
- Requêtes : `@Getter @Setter @NoArgsConstructor` et Bean Validation avec messages en français. Réponses : pas de setters.
- Jamais `@Data`. Si `@ToString` est utilisé, `@ToString.Exclude` sur le mot de passe.
- Par ressource : un DTO de création, un de modification, un de réponse.
- `RegisterRequestDto` : `username` 3 à 30, `email` valide, `firstName`, `lastName`, `password` 8 à 72 (limite de BCrypt : 72 octets)
- `LoginRequestDto` : `username`, `password`, seulement `@NotBlank` (ne pas révéler les règles de mot de passe)
- `UserDto` : `id, username, email, firstName, lastName, createdAt`. Ni `password`, ni `enabled`, ni `memberships`.
- Mapper dédié écrit à la main, en `@Component` injecté : `UserMapper` avec `toDto` et `toEntity`. Pas de MapStruct sans demande.
- `UserMapper.toEntity` ne copie jamais le mot de passe ; le service fait `setPassword(passwordEncoder.encode(...))`. Un oubli échoue alors sur le `NOT NULL` au lieu de stocker un mot de passe en clair.

## Services et transactions
- `@Transactional` sur les écritures, `@Transactional(readOnly = true)` sur les lectures
- Le mapping vers le DTO se fait dans le service, transaction ouverte, sinon `LazyInitializationException`
- `spring.jpa.open-in-view=false`
- Une entité gérée se modifie sans `save()` : Hibernate détecte le changement
- Pas d'appel interne à une méthode `@Transactional` de la même classe : il contourne le proxy
- Créer un board crée aussi « À faire », « En cours », « Terminé » (positions 1000, 2000, 3000), dans la même transaction
- Chaque opération vérifie l'appartenance au workspace, en remontant carte -> colonne -> board -> workspace, via l'unique composant `WorkspaceAccessGuard` (voir « Droits »)

## Droits
Chaque rôle a aussi les droits du suivant (`OWNER` ⊃ `ADMIN` ⊃ `MEMBER`) :
- **OWNER** (+ droits ADMIN et MEMBER) : supprimer le workspace
- **ADMIN** (+ droits MEMBER) : renommer le workspace, gérer les membres, les boards, les colonnes
- **MEMBER** : lire (workspace, boards, colonnes, cartes), gérer les cartes

Le créateur d'un workspace devient automatiquement OWNER. Un seul OWNER par workspace, jamais retirable ni rétrogradable (même par lui-même) → 409 avec le message exact « Le propriétaire du workspace ne peut être ni retiré ni rétrogradé ». Un ADMIN ou un MEMBER peut en revanche se retirer lui-même d'un workspace. Le changement de rôle n'accepte que `ADMIN`/`MEMBER` en entrée ; `OWNER` envoyé par le client → 400. Ajouter un membre par username le crée toujours `MEMBER` ; la promotion passe par un changement de rôle séparé.

Composant unique : `WorkspaceAccessGuard` (package `service`), avec `requireMembership` et `requireRole(minRole)` comparant les `ordinal()` de `WorkspaceRole`, plus un résolveur par type de ressource (`requireRoleForBoard`, `requireRoleForColumn`, `requireRoleForCard`) qui retrouve le workspace en remontant la hiérarchie. Réutilisé par tous les services métier, jamais dupliqué.

Ordre des contrôles pour la gestion des membres (changement de rôle, retrait) : appelant non membre → 403 ; (changement de rôle) rôle demandé == OWNER → 400 ; membership cible absente ou d'un autre workspace → 404 ; rôle de l'appelant insuffisant (sauf auto-retrait) → 403 ; cible OWNER → 409.

Ordre des contrôles pour `PATCH /api/cards/{id}/move` (et, par analogie sans la notion de board, pour le déplacement d'une colonne) : carte inexistante → 404 ; non-membre/rôle insuffisant → 403 (avant de révéler l'existence de la colonne cible) ; colonne cible inexistante → 404 ; colonne d'un autre board ou `previousCardId` == carte déplacée → 400 ; version périmée → 409 ; `previousCardId` absent de la colonne cible après verrouillage (écran périmé) → 409.

## Erreurs
`@RestControllerAdvice` unique, réponses en `ProblemDetail` :
- 400 : validation, et règles métier de forme (rôle `OWNER` demandé, colonne cible d'un autre board, `previousId` == élément déplacé) via `InvalidRequestException`
- 401 : non authentifié, identifiants invalides (même message pour username ou mot de passe faux), refresh token refusé
- 403 : authentifié mais non membre, ou rôle insuffisant
- 404 : ressource introuvable
- 409 : conflit de version (comparaison explicite ou `ObjectOptimisticLockingFailureException`), username ou email déjà pris, protection de l'OWNER, pointeur de déplacement périmé — via `ConflictException` pour les cas métier à message libre. Intercepter aussi `DataIntegrityViolationException` : `existsBy...` ne protège pas de deux inscriptions simultanées.

Les 401 de la chaîne de filtres n'atteignent pas l'advice : ils se configurent dans `SecurityConfig`.

## Authentification
Cible : Resource Server natif de Spring + refresh token opaque. Elle remplace `JwtAuthenticationFilter`, `JwtService` et jjwt, à supprimer une fois la migration faite.

**Access token (JWT)**
- `JwtEncoder` / `JwtDecoder` Nimbus en HS256, avec `MacAlgorithm.HS256` explicite dans le header
- Secret dans `JWT_SECRET`, en Base64, 32 octets minimum une fois décodé, vérifié au démarrage
- 15 minutes, configurable. Claims `iss`, `sub` (username), `iat`, `exp`. Aucun rôle dans le token.

**Refresh token**
- 256 bits de `SecureRandom`, 7 jours, haché en SHA-256 (pas BCrypt : il faut pouvoir le chercher en base)
- Rotation à chaque refresh, dans la même famille. Un token déjà révoqué présenté à nouveau révoque toute la famille et renvoie 401.
- Cette révocation doit être enregistrée malgré l'exception : attention au rollback.
- Uniquement en cookie `HttpOnly`, `SameSite=Strict`, `Path=/api/auth`, `Secure` configurable. Jamais dans le JSON.

**Endpoints `POST /api/auth/...`**
- `register` : 201, sans token, avec le `UserDto` créé
- `login` : `{ accessToken, tokenType, expiresIn }` + cookie, `expiresIn` en secondes
- `refresh` : même réponse, avec rotation
- `logout` : révoque la famille et supprime le cookie

**SecurityConfig**
- STATELESS, CSRF désactivé, origines CORS dans la configuration, BCrypt
- Routes publiques listées une par une, jamais `/api/auth/**` : les 4 endpoints ci-dessus, `/actuator/health`, `/ws/**`
- Token absent, invalide ou expiré : 401, jamais 403. L'interceptor Angular en dépend.

## Temps réel
- Le navigateur ne peut pas envoyer `Authorization` au handshake : `/ws/**` est ouvert, le JWT est vérifié au `CONNECT` STOMP par un `ChannelInterceptor`
- Au `CONNECT`, le `ChannelInterceptor` associe l'utilisateur authentifié à la session (`accessor.setUser(...)`), pour le retrouver au `SUBSCRIBE` sans revérifier le JWT à chaque frame
- Origines autorisées explicites pour le handshake WebSocket, lues depuis la config (même logique que `app.cors.allowed-origins`) — jamais `*`
- Refus par défaut : seul `SUBSCRIBE` sur `/topic/boards/{id}` est autorisé (après vérification d'appartenance au workspace du board) ; tout autre topic, et tout `SEND` venant d'un client, est rejeté. Les clients ne publient jamais directement sur un topic, ils passent par l'API HTTP ; le serveur est la seule source des événements STOMP
- L'appartenance au workspace est vérifiée au `SUBSCRIBE`
- Diffusion via `@TransactionalEventListener(phase = AFTER_COMMIT)`, jamais avant le commit
- L'auteur reçoit aussi son message : le client ne doit pas appliquer le changement deux fois

**Tests d'intégration** : `CONNECT` sans token refusé ; `SUBSCRIBE` d'un non-membre du workspace refusé ; `SUBSCRIBE` d'un membre accepté et événement reçu après l'action correspondante.

## Frontend
- TypeScript `strict` et `strictTemplates`. Composants standalone, un dossier par fonctionnalité, smart / présentation
- NgRx seulement pour l'état partagé ou complexe. Reactive Forms.
- Désabonnement systématique (`takeUntilDestroyed`)
- Access token en mémoire, jamais en `localStorage` ; `withCredentials: true` sur `/api/auth/*`
- Interceptor : refresh sur 401 seulement, un seul refresh partagé entre requêtes simultanées
- Déplacement de carte : mise à jour optimiste, rollback et message sur 409

## À trancher : pose la question, ne choisis pas seul
- **Évolutions proposées, non retenues à ce jour** : Flyway, `BaseEntity` commune, `Instant` au lieu de `LocalDateTime`, MapStruct

## Git
- Conventional Commits, commits petits et cohérents
- Avant CHAQUE commit, sans exception, demande-moi le type et le message. Utilise exactement le texte que je donne : pas de reformulation, pas d'ajout, pas de ligne Co-Authored-By. Un accord donné pour un commit ne vaut pas pour les suivants, même si un plan validé prévoit de committer.
- Renommage de casse seule (`DTO` -> `Dto`) : `git mv` en deux temps, sinon Git ne le voit pas et la CI Linux échoue
- Ne jamais lire, afficher ni committer `.env`

## Terminé veut dire
Code + tests, et la suite de tests du côté modifié passe. À tester en priorité côté backend : parcours d'auth, 401 sans token, 403 pour un non-membre, 409 sur version périmée.

Quand un test échoue, chercher d'abord la cause. Si la situation ne peut pas se produire en vrai, corriger le test. Ne jamais modifier le code de production uniquement pour faire passer un test. Les tests d'intégration des controllers ne sont pas `@Transactional`.
