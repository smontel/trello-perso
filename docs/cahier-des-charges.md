# Cahier des charges

Application de type Trello/Jira simplifiée : des espaces de travail contiennent des tableaux, des colonnes (statuts) et des cartes (tâches), que plusieurs utilisateurs modifient en simultané avec mise à jour en temps réel.

## V1 (MVP)
- Authentification : inscription, connexion, JWT, refresh token
- CRUD workspaces
- CRUD boards rattachés à un workspace
- CRUD colonnes et cartes, avec drag & drop
- Invitation de membres à un workspace (rôles OWNER, ADMIN, MEMBER)
- Temps réel : une carte déplacée ou modifiée est mise à jour instantanément chez les autres utilisateurs connectés au même board (WebSocket)

## V2
- Commentaires sur les cartes
- Historique d'activité par board
- Notifications in-app et WebSocket
- Filtres et recherche de cartes
- Étiquettes colorées
- Mode invité en lecture seule

## Livraison
- docker-compose complet : postgres, backend, frontend
- GitHub Actions : build et tests à chaque push
- README avec captures d'écran et schéma d'architecture
