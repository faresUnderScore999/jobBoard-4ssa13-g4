# Documentation API - AutismCare Microservices

Cette documentation regroupe les contrats d'API REST pour l'ensemble des microservices de la plateforme AutismCare. Elle inclut les endpoints, les rôles, les codes de réponse HTTP, ainsi que des exemples de payloads (JSON) pour faciliter l'intégration côté Frontend ou entre services.

---

## Table des matières
1. [Schedule Service (Emploi du temps)](#1-schedule-service)
2. [Consultation Service (Rendez-vous)](#2-consultation-service)
3. [Course Service (Cours & Évaluations)](#3-course-service)
4. [Game Service (Jeux & Récompenses)](#4-game-service)
5. [Event Service (Événements)](#5-event-service)
6. [Communication Service (Pictogrammes & Tableaux)](#6-communication-service)
7. [Resource Service (Ressources médias)](#7-resource-service)
8. [Communications Inter-services](#8-communications-inter-services)
9. [Lexique des Codes HTTP](#9-lexique-des-codes-http)

---

## 1. Schedule Service
**Base URL :** `/api/schedule`

Ce service gère le planning, les activités et les rappels des enfants.

| Méthode | Endpoint | Rôle | Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `/{childId}?view=week` | Planning du jour ou de la semaine | 200, 403, 404 |
| `POST` | `/{childId}/activities` | Ajouter une activité | 201, 400, 409 |
| `PUT` | `/activities/{id}` | Modifier une activité | 200, 404, 409 |
| `PATCH` | `/activities/{id}/status` | Statut : fait ou non réalisé | 200, 400, 404 |
| `DELETE` | `/activities/{id}` | Supprimer une activité | 204, 404 |
| `POST` | `/activities/{id}/reminder` | Programmer un rappel | 201, 404 |

**Exemple : Ajouter une activité (`POST /api/schedule/child123/activities`)**
```json
// Request Body
{
  "title": "Séance d'orthophonie",
  "type": "THERAPY",
  "startAt": "2023-11-20T14:00:00",
  "durationMin": 45
}

// Response 201 Created
{
  "id": 101,
  "title": "Séance d'orthophonie",
  "status": "PLANNED"
}
```

## 2. Consultation Service
**Base URL :** `/api/consultations`

Gère la prise de rendez-vous avec les spécialistes, les disponibilités et les notes de suivi.

| Méthode | Endpoint | Rôle | Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `/specialists` | Liste des spécialistes | 200, 400 |
| `POST` | `/specialists/{id}/availabilities` | Ajouter une disponibilité | 201, 400, 403, 409 |
| `POST` | `/appointments` | Prendre un rendez-vous | 201, 400, 403, 404, 409 |
| `GET` | `/appointments?childId=` | Historique d'un enfant | 200, 403 |
| `PUT` | `/appointments/{id}` | Modifier un rendez-vous | 200, 400, 404, 409 |
| `PATCH` | `/appointments/{id}/status` | Confirmer / terminer / annuler | 200, 403, 404, 409 |
| `POST` | `/appointments/{id}/notes` | Ajouter une note de suivi | 201, 403, 404 |

**Exemple : Prendre un rendez-vous (`POST /api/consultations/appointments`)**
```json
// Request Body
{
  "childId": "child123",
  "parentId": "parent456",
  "specialistId": "spec789",
  "startAt": "2023-11-25T10:00:00",
  "mode": "EN_LIGNE"
}

// Response 201 Created
{
  "appointmentId": "uuid-1234-5678",
  "status": "EN_ATTENTE"
}
```

> (Note : Le code 409 est retourné si le créneau est déjà réservé).

## 3. Course Service
**Base URL :** `/api/courses`

Gestion du catalogue de cours, du contenu pédagogique et des affectations aux enfants.

| Méthode | Endpoint | Rôle | Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `?categorie=&niveau=&age=&page=&size=` | Liste filtrée et paginée | 200, 400 |
| `GET` | `/{id}` | Détail d'un cours | 200, 404 |
| `POST` | `/` | Créer un cours | 201, 400, 401, 403, 404 |
| `PUT` | `/{id}` | Modifier un cours | 200, 400, 401, 403, 404 |
| `DELETE` | `/{id}` | Supprimer un cours | 204, 401, 403, 404 |
| `GET` | `/{id}/contents` | Lister les contenus du cours | 200, 404 |
| `POST` | `/{id}/contents` | Ajouter un contenu (image, vidéo, etc.) | 201, 400, 403, 404, 413, 415 |
| `DELETE` | `/{id}/contents/{contentId}` | Retirer un contenu | 204, 403, 404 |
| `POST` | `/{id}/assignments` | Affecter le cours à des enfants | 201, 400, 403, 404, 409, 422 |

**Exemple : Affecter un cours (`POST /api/courses/12/assignments`)**
```json
// Request Body
{
  "childIds": ["child123", "child456"]
}

// Response 201 Created
{
  "message": "Cours affecté avec succès",
  "assignedCount": 2
}
```

> (Codes spécifiques : 413 fichier trop lourd, 415 type non supporté, 422 âge hors cible).

## 4. Game Service

La passerelle locale est accessible sur `http://localhost:8085`. Les chemins du
tableau incluent déjà le préfixe `/games`. Le proxy Angular ajoute `/backend`
dans le navigateur et le retire avant de transmettre la requête à la passerelle.

| Méthode | Chemin | Fonction |
|---|---|---|
| GET | `/games/ping` | Vérifier la disponibilité du service |
| GET, POST | `/games/games` | Lister ou créer des jeux |
| GET, PUT, DELETE | `/games/games/{id}` | Consulter, modifier ou supprimer un jeu |
| POST | `/games/games/activate` | Activer les jeux à partir d’une liste d’identifiants |
| GET | `/games/games/{id}/events` | Lister les événements associés au jeu |
| GET | `/games/games/{gameId}/levels` | Lister les niveaux du jeu |
| GET | `/games/games/{gameId}/sessions` | Lister les parties du jeu pour les administrateurs et spécialistes |
| GET, POST | `/games/levels`, `/games/rewards` | Lister ou créer des niveaux ou des récompenses |
| GET, PUT, DELETE | `/games/levels/{id}`, `/games/rewards/{id}` | Consulter, modifier ou supprimer un élément |
| GET, POST | `/games/sessions/me` | Consulter ou enregistrer ses propres parties |
| DELETE | `/games/sessions/me/{id}` | Supprimer une de ses parties |
| GET, POST | `/games/sessions` | Lister ou créer des parties pour les administrateurs et spécialistes |
| GET, PUT, DELETE | `/games/sessions/{id}` | Consulter une partie accessible ou la gérer avec les droits requis |

Pour enregistrer une partie, envoyer `POST /games/sessions/me` avec un jeton
Bearer et le corps JSON ci-dessous. Le serveur déduit le joueur du jeton et
renvoie `201 Created` avec l’en-tête `Location` de la partie créée.

```json
{
  "gameId": 5,
  "score": 850
}
```

### Cours et exercices du service de jeux

Les onglets **Courses** et **Exercises** exigent un jeton Bearer. Chaque requête
déclenche deux appels synchrones OpenFeign. Le service transmet le jeton
uniquement à `resource-service`.

| Requête via la passerelle | Premier appel | Second appel | Champ de la réponse |
|---|---|---|---|
| `GET /games/courses` | `cours-service` | `resource-service` | `suggestedExercises` |
| `GET /games/exercises` | `resource-service` | `cours-service` | `suggestedCourses` |

Les appels internes utilisent `GET /cours/courses` et `GET /api/resources?type=EXERCISE`.
Les deux requêtes de la passerelle ne prennent ni paramètre ni corps.
Chaque élément propose jusqu’à trois titres distincts de l’autre catalogue dont
les tranches d’âge se recoupent. Un clic sur un titre ouvre l’autre onglet et
affiche les éléments portant ce titre.

| Code | Signification |
|---|---|
| 200 | Tableau JSON des résultats, ou `[]` si le catalogue est vide |
| 401, 403 | Jeton manquant ou invalide, ou accès refusé |
| 502 | Corps de réponse absent dans un service appelé |
| 503 | Échec d’un appel au catalogue, sans résultat partiel |

Consultez les [exemples de requêtes et de réponses](../Backend/game-service/API_ENDPOINTS.md#courses-and-exercises).

## 5. Event Service
**Base URL :** `/api/events`

Calendrier des événements communautaires et gestion des inscriptions.

| Méthode | Endpoint | Rôle | Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `/` | Calendrier des événements | 200 |
| `POST` | `/` | Créer un événement | 201, 400, 403 |
| `PUT` | `/{id}` | Modifier un événement | 200, 403, 404 |
| `POST` | `/{id}/registrations` | S'inscrire à un événement | 201, 404, 409 |
| `DELETE` | `/{id}/registrations/{userId}` | Annuler une inscription | 204, 404 |
| `GET` | `/{id}/registrations` | Liste des inscrits | 200, 403, 404 |

> (Note : Le code 409 est retourné si l'événement est complet).

**Exemple : Créer un événement (`POST /api/events/`)**
```json
// Request Body
{
  "title": "Atelier dessin thérapeutique",
  "description": "Atelier créatif pour enfants autistes",
  "startAt": "2023-12-01T14:00:00",
  "durationMin": 60,
  "location": "Centre AutismCare, Paris",
  "maxParticipants": 12
}

// Response 201 Created
{
  "eventId": "evt-98765",
  "title": "Atelier dessin thérapeutique",
  "status": "PUBLISHED",
  "registrationsCount": 0
}
```

**Exemple : S'inscrire à un événement (`POST /api/events/evt-98765/registrations`)**
```json
// Request Body
{
  "userId": "parent456",
  "childId": "child123"
}

// Response 201 Created
{
  "registrationId": 301,
  "eventId": "evt-98765",
  "status": "CONFIRMED"
}
```

## 6. Communication Service
**Base URL (via gateway :8085) :** `/communications`

Pictogrammes CAA, tableaux de communication et demandes des enfants (MongoDB).

| Méthode | Endpoint | Rôle | Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `/pictograms?category=` | Bibliothèque de pictogrammes (filtre catégorie) | 200 |
| `GET` | `/pictograms?ids=a,b` | Pictogrammes par identifiants (ordre conservé) | 200, 404 |
| `GET` | `/pictograms/{id}` | Détail d'un pictogramme | 200, 404 |
| `POST` | `/pictograms` | Créer un pictogramme | 201, 400 |
| `PUT` | `/pictograms/{id}` | Modifier un pictogramme | 200, 400, 404 |
| `DELETE` | `/pictograms/{id}` | Supprimer (refusé s'il est utilisé dans un tableau) | 204, 404, 409 |
| `POST` | `/boards` | Créer un tableau (8/16/32 cases selon le niveau 1/2/3) | 201, 400, 404 |
| `GET` | `/boards/{id}` | Tableau avec ses pictogrammes | 200, 404 |
| `GET` | `/boards/child/{childId}` | Tableaux de l'enfant | 200 |
| `PUT` | `/boards/{id}/items` | Modifier les pictogrammes / leur ordre | 200, 400, 404 |
| `DELETE` | `/boards/{id}` | Supprimer un tableau | 204, 404 |
| `POST` | `/boards/{id}/requests` | Envoyer une demande (enfant) | 201, 400, 404 |
| `GET` | `/requests/child/{childId}` | Historique des demandes | 200 |
| `PATCH` | `/requests/{id}/status` | SENT → ACKNOWLEDGED → RESOLVED | 200, 400, 404 |

**Règles métier :** pas de doublon dans un tableau ; un pictogramme ne peut pas être plus complexe que le niveau du tableau ;
la phrase de la demande est reconstruite à partir des libellés ; une demande contenant un pictogramme `URGENCE` est `URGENT` ;
le statut avance d'une étape à la fois.

**Exemple : Envoyer une demande (`POST /communications/boards/{boardId}/requests`)**
```json
// Request Body
{ "childId": "child123", "pictogramIds": ["p-je-veux", "p-boire"] }

// Response 201 Created
{ "id": "...", "sentence": "Je veux boire", "priority": "NORMAL", "status": "SENT", "sentAt": "2026-12-09T10:15:00" }
```

### Communication synchrone (OpenFeign, appel par nom Eureka)

| Méthode | Endpoint | Services appelés | Logique métier |
| :--- | :--- | :--- | :--- |
| `POST` | `/pictograms/import/{resourceId}?category=` | resource-service | Seule une ressource `IMAGE` devient un pictogramme ; niveau FACILE/MOYEN/DIFFICILE → 1/2/3 ; doublon refusé (409) |
| `POST` | `/boards/{id}/adapt-to-mastery` | cours-service | Maîtrise moyenne des compétences < 40 % → niveau 1, < 70 % → 2, sinon 3 ; retire les pictogrammes trop complexes |
| `GET` | `/children/{childId}/report` | consultation-service + game-service | Bilan pour le spécialiste : stats des demandes, prochain RDV, tendance des jeux, alertes (ex. demandes urgentes sans RDV prévu) ; tolère un service indisponible |
| `GET` | `/children/{childId}/schedule?date=` | consultation-service + event-server | Emploi du temps visuel du jour (RDV + événements inscrits), trié par heure, chaque élément avec son pictogramme |

### Communication asynchrone (RabbitMQ)

Exchange `communication.exchange` (topic), lancer RabbitMQ avec `docker compose -f Backend/RabbitMQ/docker-compose.yml up -d`.

| Déclencheur (producteur) | Routing key → file | Traitement (consommateur) |
| :--- | :--- | :--- |
| Demande contenant un pictogramme `URGENCE` | `communication.request.urgent` → `communication.urgent-alerts` | Notification `DEMANDE_URGENTE` ; `ESCALADE` si ≥ 3 demandes urgentes non résolues en 1 h |
| Toute demande envoyée | `communication.request.sent` → `communication.request-analytics` | Incrémente l'usage des pictogrammes et réordonne le tableau (les plus utilisés en premier) |
| Tableau adapté au niveau de l'enfant | `communication.board.adapted` → `communication.board-notifications` | Historique du niveau + notification `TABLEAU_ADAPTE` (progrès ou simplification) |

**Événements reçus des autres microservices** (communication asynchrone inter-services) :

| Producteur | File | Traitement dans communication-service |
| :--- | :--- | :--- |
| consultation-service | `consultation.confirmed` | Notification `RDV_CONFIRME` + pictogramme « rendez-vous » ajouté aux tableaux de l'enfant (anticipation) |
| consultation-service | `consultation.cancelled` | `CHANGEMENT_PROGRAMME` si annulation tardive (< 24 h), sinon `RDV_ANNULE` |
| consultation-service | `consultation.note-shared` | Notification `NOTE_PARTAGEE` avec l'aperçu de la note |
| game-service | `game.played` | 3 parties réussies d'affilée (score ≥ 80) → notification `PROGRESSION` |

| Méthode | Endpoint | Rôle | Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `/notifications/child/{childId}?unreadOnly=` | Notifications produites par les consommateurs | 200 |
| `PATCH` | `/notifications/{id}/read` | Marquer comme lue | 200, 404 |
| `GET` | `/boards/{id}/history` | Historique des niveaux du tableau | 200 |

## 7. Resource Service
**Base URL :** `/api/resources`

Gestion des fichiers médias (vidéos, images, documents) et des catégories.

| Méthode | Endpoint | Rôle | Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `/` | Liste des ressources | 200, 400 |
| `GET` | `/{id}` | Détail d'une ressource | 200, 404 |
| `POST` | `/` | Créer une ressource | 201, 400, 401, 403 |
| `PUT` | `/{id}` | Modifier une ressource | 200, 400, 401, 403, 404 |
| `DELETE` | `/{id}` | Supprimer une ressource | 204, 401, 403, 404 |
| `GET` | `?category=&type=` | Filtrer les ressources | 200, 400 |

## 8. Communications Inter-services

L'architecture repose sur des communications synchrones et asynchrones.

### A. Communication Synchrone (OpenFeign)

Utilisée lorsqu'un service a besoin d'une réponse immédiate d'un autre service.

**Exemple :** Le service course-eval-service a besoin de récupérer un média.

- **Appel :** `GET http://resource-service/api/resources/{id}`
- **Mécanisme :** Client Feign configuré avec un load-balancer.

### B. Communication Asynchrone (RabbitMQ)

Utilisée pour découpler les services et déclencher des actions en arrière-plan (Event-Driven).

#### Événement : ConsultationConfirmed
- **Émetteur :** consultation-service
- **Données :** appointmentId, childId, parentId, début, fin, mode
- **Consommateur :** schedule-service
- **Effet :** Ajoute automatiquement le rendez-vous dans le planning de l'enfant.

#### Événement : ConsultationCancelled
- **Émetteur :** consultation-service
- **Données :** appointmentId, childId, parentId, motif
- **Consommateur :** schedule-service
- **Effet :** Retire le rendez-vous du planning.

#### Événement : resource.created
- **Émetteur :** resource-service
- **Consommateurs :** À définir avec l'équipe (ex: course-service pour mettre à jour un cache).

## 9. Lexique des Codes HTTP

| Code | Signification | Description |
| :--- | :--- | :--- |
| 200 | OK | La requête a réussi. |
| 201 | Created | La ressource a été créée avec succès (suite à un POST). |
| 204 | No Content | La requête a réussi, mais il n'y a pas de contenu à renvoyer (souvent suite à un DELETE). |
| 400 | Bad Request | La requête est mal formée ou contient des données invalides. |
| 401 | Unauthorized | L'utilisateur n'est pas authentifié (token manquant ou invalide). |
| 403 | Forbidden | L'utilisateur est authentifié, mais n'a pas les droits (rôle insuffisant). |
| 404 | Not Found | La ressource demandée n'existe pas. |
| 409 | Conflict | Conflit avec l'état actuel de la ressource (ex: créneau déjà réservé, événement complet). |
| 413 | Payload Too Large | Le fichier envoyé est trop volumineux. |
| 415 | Unsupported Media Type | Le format du fichier n'est pas supporté. |
| 422 | Unprocessable Entity | La requête est bien formée, mais impossible à traiter (ex: âge de l'enfant hors cible). |
