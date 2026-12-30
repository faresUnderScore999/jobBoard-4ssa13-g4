# AutismCare - Plateforme d'Accompagnement pour Enfants Autistes

AutismCare est une application web microservices offrant des outils interactifs, éducatifs et organisationnels pour les enfants autistes, leurs parents, éducateurs et spécialistes.

## Lancement simultané avec Docker Compose

Le [fichier Compose](docker-compose.yml) lance 16 conteneurs avec Docker Compose v2.24.4 ou plus récent. PostgreSQL reste distant. Les services de cours, de ressources et de communication utilisent MongoDB en local par défaut.

### Préparer les connexions

- `event-server`, `game-service`, `consultation-service` et `cours-service` utilisent leurs fichiers `application.properties` montés en lecture seule. Le planning utilise son fichier `db.js`. Vérifiez les connexions distantes dans ces fichiers avant le démarrage.
- Keycloak reprend les paramètres de [sa configuration existante](Keycloak/docker-compose.yml). Sur un nouveau clone, vérifiez que les mots de passe de remplacement ont été renseignés. Le domaine `AutismCare` doit déjà exister sur la base distante.
- Le conteneur `mongo` fournit les bases locales `coursdb` et `resource_db` (volume `mongodata`). `communication-service` a son propre conteneur MongoDB, `communication-db`, avec la base `communicationdb` (volume `communicationdata`). Les volumes conservent les données entre les redémarrages. Ces conteneurs démarrent vides et ne reprennent pas automatiquement les données d’un MongoDB déjà installé sur la machine. Pour utiliser un autre serveur MongoDB pour les cours, définissez `MONGODB_URI` avant de lancer Compose.

### Démarrer depuis la racine du dépôt

Arrêtez les instances locales qui occupent les mêmes ports avant de démarrer la pile. Évitez les lancements en double sur une même base distante, notamment pour Keycloak et les producteurs de messages. Au démarrage, Hibernate peut mettre à jour le schéma distant selon la configuration de chaque service.

```sh
cd Backend
docker compose up -d --build --wait --wait-timeout 480
docker compose ps
```

Le [fichier Compose](docker-compose.yml) attend que les contrôles de santé des dépendances réussissent avant de lancer le service suivant. Les services indépendants démarrent en parallèle.

1. MongoDB, RabbitMQ, Keycloak et les deux serveurs Eureka démarrent ensemble.
2. Les profils Eureka `peer1` et `peer2` se déclarent mutuellement, sans dépendance de démarrage circulaire.
3. La passerelle attend Keycloak et les deux registres.
4. Les services de planning, de cours et de consultation attendent la passerelle et leurs dépendances techniques.
5. Le service des événements attend les cours et le planning. Le service des jeux attend les événements, puis le service des ressources attend les jeux. Le service de communication attend les ressources et les consultations.

Les URL des deux registres sont fournies aux clients Java et Node.js. Dans les tableaux de bord, vérifiez les inscriptions après le premier cycle de synchronisation.

| Interface | URL locale | Variable du port hôte |
|---|---|---|
| Eureka 1 | http://localhost:8761 | `EUREKA_PORT_1` |
| Eureka 2 | http://localhost:8762 | `EUREKA_PORT_2` |
| Passerelle | http://localhost:8085 | `GATEWAY_PORT` |
| Keycloak | http://localhost:8180 | `KEYCLOAK_PORT` |
| Console RabbitMQ | http://localhost:15672 | `RABBIT_UI_PORT` |

Si les services locaux occupent déjà ces ports, utilisez cette variante depuis `Backend`. Gardez les variables exportées pour les commandes suivantes.

```sh
export EUREKA_PORT_1=18761 EUREKA_PORT_2=18762 GATEWAY_PORT=18085
export KEYCLOAK_PORT=18180 RABBIT_UI_PORT=25672
docker compose up -d --build --wait --wait-timeout 480
```

RabbitMQ utilise un volume Docker dédié. La console de développement est accessible avec `autismcare` et `local-rabbit`. Les ports publiés sont limités à la boucle locale.

### Bases de données dans Docker

[docker-compose.db.yml](docker-compose.db.yml) remplace les bases distantes des microservices par des conteneurs locaux : une base PostgreSQL pour `consultation-service`, `event-server`, `game-service` et `schedule-service`, et une base `coursdb` dans le conteneur `mongo`. Seul Keycloak garde sa base distante.

```sh
docker compose -f docker-compose.yml -f docker-compose.db.yml up -d --build --wait --wait-timeout 480
./import-demo-data.sh
```

Les bases démarrent vides. Le script (à lancer dans Git Bash) y copie les données distantes sans les modifier, et remplace les données locales.

### Diagnostic et arrêt

```sh
docker compose logs --tail=50 eureka-peer1 eureka-peer2 gateway
docker compose down
```

La commande d’arrêt conserve les volumes MongoDB et RabbitMQ. Les bases distantes ne sont pas gérées par Compose.

## Images Docker

Depuis la racine du dépôt, avec Docker et BuildKit, cette commande construit les neuf images locales.

```sh
./Backend/build-images.sh
```

Pour construire une seule image, utilisez le dossier du microservice comme contexte.

```sh
docker build -t autismcare/event-server:local Backend/event-server
docker image ls 'autismcare/*'
```

Chaque image porte le nom `autismcare/<dossier>:local`. La compilation Java 25 avec Maven et l’installation des dépendances Node.js 24 se font dans Docker. Le script ne démarre aucun service.

| Dossier | Port interne par défaut | Variables de connexion à fournir au démarrage |
|---|---|---|
| `eureka-server` | 8761 | Aucune pour une instance autonome |
| `gateway` | 8085 | Aucune pour la base de données |
| `communication-service` | 8087 | `SPRING_MONGODB_URI` |
| `consultation-service` | 8080 | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` |
| `cours-service` | 8080 | `SPRING_MONGODB_URI` |
| `event-server` | 8080 | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` |
| `game-service` | 8080 | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` |
| `resource-service` | 8086 | `MONGODB_URI` |
| `schedule-service` | 8080 | `DATABASE_URL` |

Les services utilisent un réseau Docker commun où les noms `eureka-server`, `rabbitmq` et `keycloak` désignent les conteneurs correspondants. Les ports internes peuvent être identiques dans plusieurs conteneurs. Pour exposer plusieurs services sur la machine hôte, choisissez des ports hôtes distincts.

### Exemple de démarrage manuel sans Compose

Créez le réseau une fois, puis lancez Eureka et la passerelle.

```sh
docker network create autismcare
docker run -d --network autismcare --name eureka-server -p 8761:8761 autismcare/eureka-server:local
docker run -d --network autismcare --name gateway -p 8085:8085 autismcare/gateway:local
```

Pour lancer le service des événements, démarrez aussi RabbitMQ sur ce réseau et exportez les trois variables PostgreSQL dans votre terminal. Utilisez une URL JDBC accessible depuis le conteneur.

```sh
docker run -d --network autismcare --name event-server \
  -e SPRING_DATASOURCE_URL -e SPRING_DATASOURCE_USERNAME -e SPRING_DATASOURCE_PASSWORD \
  autismcare/event-server:local
```

Pour changer la connexion RabbitMQ, utilisez `SPRING_RABBITMQ_HOST`, `SPRING_RABBITMQ_USERNAME` et `SPRING_RABBITMQ_PASSWORD` pour Java, ou `RABBITMQ_HOST`, `RABBITMQ_USERNAME` et `RABBITMQ_PASSWORD` pour Node.js. Pour Eureka, configurez `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE` pour Java ou `EUREKA_HOST` et `EUREKA_PORTS` pour Node.js.

[Keycloak](Keycloak/docker-compose.yml) et [RabbitMQ](RabbitMQ/docker-compose.yml) utilisent déjà leurs images officielles. Si vous les démarrez avec leurs fichiers Compose, rattachez leurs conteneurs au réseau `autismcare`. La passerelle vérifie l’émetteur `http://localhost:8180/realms/AutismCare` et récupère les clés via `http://keycloak:8080`.

## 📁 Structure du Dépôt

```text
Projet-AWD/
├── Backend/
│   ├── api-gateway/
│   ├── discovery-service/
│   ├── schedule-service/          # Microservice commun
│   ├── consultation-service/ (molka)
│   ├── course-eval-service/ (dora)
│   ├── game-service/ (rouem)
│   ├── event-service/ (fares)
│   ├── communication-service/ (zakaria)
│   └── resource-service/ (ahmed)
```

## 🛠️ Détail des Composants

### api-gateway/
Point d'entrée unique pour toutes les requêtes clientes provenant du Frontend.

Responsabilités : routage des requêtes, équilibrage de charge, limitation de taux, et filtres de sécurité/JWT globaux.

### discovery-service/
Registre de services (Netflix Eureka / Consul).

Responsabilités : enregistrement et découverte dynamique des services. Permet aux microservices de se trouver et communiquer entre eux sans adresses IP ou ports codés en dur.

### schedule-service/
Microservice commun pour la gestion des plannings et rendez-vous.

### consultation-service/
Gestion des consultations et suivis des enfants autistes.

### course-eval-service/
Évaluation des cours et apprentissages.

### game-service/
Jeux éducatifs interactifs adaptés.

### event-service/
Gestion des événements et notifications.

### resource-service/
Gestion des ressources et documents partagés.

### communication-service/
Bibliothèque de pictogrammes pour la communication des enfants autistes.

Responsabilités : bibliothèque de pictogrammes par catégorie (besoins, émotions, nourriture, activités, lieux) ; tableaux personnalisables par enfant gérés par les parents et éducateurs ; construction de demandes ou de choix par l'enfant en tapant sur des pictogrammes (ex. « Je veux + eau ») ; historique des requêtes de l'enfant visible aux parents et éducateurs ; pictogrammes favoris et fréquemment utilisés.


cd /home/yamaha/Desktop/jobBoard-4ssa13-g4
chmod +x Backend/start-backend.sh
./Backend/start-backend.sh
# in another terminal, watch logs:
tail -f Backend/logs/eureka-peer1.log
tail -f Backend/logs/game-server.log
