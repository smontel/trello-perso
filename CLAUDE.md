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
- `boards` : `List<Board>`, `mappedBy = "workspace"`
- `memberships` : `List<WorkspaceMembership>`, `mappedBy = "workspace"`
- Dates

**WorkspaceMembership**
- `workspace` : ManyToOne, `workspace_id`
- `user` : ManyToOne, `user_id`
- `role` : `WorkspaceRole`, non null
- Contrainte unique sur (`user_id`, `workspace_id`) : pas de double adhésion
- Pas de dates

**Board**
- `name` : String, non null
- `workspace` : ManyToOne, `workspace_id`
- `columns` : `List<TaskColumn>`, `mappedBy = "board"`
- Dates

**TaskColumn** (nommée ainsi pour éviter la confusion avec `@Column`)
- `name` : String, non null
- `position` : Integer, non null
- `board` : ManyToOne, `board_id`
- `cards` : `List<Card>`, `mappedBy = "taskColumn"`
- `version` : Long, `@Version`
- Dates

**Card**
- `name` : String, non null (le champ s'appelle `name`, pas `title`)
- `description` : `@Column(columnDefinition = "TEXT")`, sinon limitée à 255 caractères
- `position` : Integer, non null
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
- `WorkspaceRole` : `OWNER, ADMIN, MEMBER`. OWNER évite un workspace sans administrateur.
- `CustomPriority` : `CRITICAL, HIGH, MEDIUM, LOW`

### Repositories
Naviguer par l'id de la relation : `findByWorkspaceId(Long)`, jamais `findByWorkspace(Long)`, qui échoue car la propriété est de type `Workspace`.
- `UserRepository` : `findByUsername`, `existsByUsername`, `existsByEmail`
- `WorkspaceMembershipRepository` : `findByUserId`, `findByUserIdAndWorkspaceId`
- `BoardRepository` : `findByWorkspaceId`
- `TaskColumnRepository` : `findByBoardIdOrderByPosition`
- `CardRepository` : `findByTaskColumnIdOrderByPosition`
- `RefreshTokenRepository` : `findByTokenHash`, plus la révocation d'une famille

### Reste à corriger sur le modèle (si ce n'est pas déjà fait)
- Initialiser les `@OneToMany`, ajouter `nullable = false` aux `@JoinColumn`
- Renommer `findTByBoardIdOrderByPosition` et le paramètre `columnTaskId` en `taskColumnId`
- Ajouter `existsByUsername` et `existsByEmail`, créer `RefreshToken`

### Schéma
`ddl-auto=update` ne modifie pas les colonnes existantes. Après un changement de contrainte ou de type, il faut une base vide : `docker compose down -v` puis `up -d`. Cette commande efface les données : demande avant de la lancer.

## Concurrence : règle centrale du projet
`@Version` ne suffit pas : si le service relit la carte puis la modifie, il compare la dernière version à elle-même. Le client doit renvoyer la version qu'il a affichée.
1. Le DTO de réponse contient `version`.
2. Toute requête de modification ou de déplacement contient `version`.
3. Le service la compare à celle de l'entité ; si elle diffère, 409.
4. `ObjectOptimisticLockingFailureException` (requêtes simultanées) donne aussi 409.
5. Après modification, faire un `flush` avant de mapper : sinon le DTO contient l'ancienne version et la modification suivante du client échoue en 409.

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
- Créer un board crée aussi « À faire », « En cours », « Terminé » (positions 0, 1, 2), dans la même transaction
- Chaque opération vérifie l'appartenance au workspace, en remontant carte -> colonne -> board -> workspace

## Erreurs
`@RestControllerAdvice` unique, réponses en `ProblemDetail` :
- 400 : validation
- 401 : non authentifié, identifiants invalides (même message pour username ou mot de passe faux), refresh token refusé
- 403 : authentifié mais non membre, ou rôle insuffisant
- 404 : ressource introuvable
- 409 : conflit de version, username ou email déjà pris. Intercepter aussi `DataIntegrityViolationException` : `existsBy...` ne protège pas de deux inscriptions simultanées.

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
- L'appartenance au workspace est vérifiée au `SUBSCRIBE`
- Diffusion après le commit de la transaction, jamais avant
- L'auteur reçoit aussi son message : le client ne doit pas appliquer le changement deux fois

## Frontend
- TypeScript `strict` et `strictTemplates`. Composants standalone, un dossier par fonctionnalité, smart / présentation
- NgRx seulement pour l'état partagé ou complexe. Reactive Forms.
- Désabonnement systématique (`takeUntilDestroyed`)
- Access token en mémoire, jamais en `localStorage` ; `withCredentials: true` sur `/api/auth/*`
- Interceptor : refresh sur 401 seulement, un seul refresh partagé entre requêtes simultanées
- Déplacement de carte : mise à jour optimiste, rollback et message sur 409

## À trancher : pose la question, ne choisis pas seul
- **Positions des cartes** : renuméroter la colonne ou espacer les positions. Renuméroter via les entités incrémente la `version` des voisines et peut créer de faux 409.
- **Suppressions** : aucune cascade n'est définie. Supprimer un workspace, un board ou une colonne non vide échoue aujourd'hui sur la clé étrangère.
- **Droits exacts** de OWNER, ADMIN et MEMBER
- **Évolutions proposées, non retenues à ce jour** : Flyway, `BaseEntity` commune, `Instant` au lieu de `LocalDateTime`, MapStruct

## Git
- Branches `feature/xxx` et `fix/xxx`, Conventional Commits, commits petits et cohérents
- Renommage de casse seule (`DTO` -> `Dto`) : `git mv` en deux temps, sinon Git ne le voit pas et la CI Linux échoue
- Ne jamais lire, afficher ni committer `.env`

## Terminé veut dire
Code + tests, et la suite de tests du côté modifié passe. À tester en priorité côté backend : parcours d'auth, 401 sans token, 403 pour un non-membre, 409 sur version périmée.
