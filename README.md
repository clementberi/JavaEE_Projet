# Le dîner des philosophes en microservices

Du comportement naïf à l'exclusion mutuelle et à l'interblocage.

## Architecture

| Service | Port local | Rôle |
|---|---|---|
| `philosopher-service` | 8081 à 8085 | Un philosophe par instance : `THINKING → HUNGRY → EATING → DONE` |
| `monitor-service` | 8080 | Reçoit les événements (REST ou Kafka) et sert le tableau de bord |
| `supervisor-service` | 8090 | Gère les fourchettes |

Le philosophe `i` utilise la fourchette gauche `i` et la fourchette droite `(i+1) mod N`.

Chaque événement `HUNGRY`, `EATING` ou `DONE` porte une horloge logique propre au philosophe :

```json
{"philosopherId": 1, "state": "EATING", "logicalClock": 5, "timestamp": "2026-01-01T12:00:00Z"}
```

`THINKING` n'est pas transmis : un philosophe qui réfléchit après un repas apparaît en `DONE`.

### Modes

| `philosopher.mode` | Partie | Comportement |
|---|---|---|
| `SPOILED` (défaut) | 1 | Aucune ressource partagée |
| `NAIVE_SUPERVISOR` | 2 | Fourchettes demandées une par une |
| `UNSAFE_BOTH` | 3.1 | Les deux fourchettes ensemble, sans verrou |
| `SAFE_LOCK` | 3.2 | Les deux fourchettes ensemble, avec verrou |

### Propriétés principales

| Propriété | Défaut |
|---|---|
| `philosopher.id` / `philosopher.total` | `0` / `5` |
| `philosopher.min-delay-ms` / `philosopher.max-delay-ms` | `1000` / `3000` |
| `philosopher.retry-delay-ms` | `500` |
| `philosopher.pause-between-forks-ms` (mode naïf) | `0` |
| `monitor.url` / `supervisor.url` | `http://localhost:8080` / `http://localhost:8090` |
| `supervisor.forks.count` (à garder égal à `philosopher.total`) | `5` |
| `supervisor.unsafe.delay-ms` (rester sous 2000) | `0` |
| `app.kafka.enabled` | `false` |

### API

| Service | Requête |
|---|---|
| Moniteur | `POST /events`, `GET /api/status`, `GET /api/events` |
| Superviseur | `GET /forks`, `GET /forks/{id}/available`, `POST /forks/reset` |
| Superviseur | `POST /forks/{id}/acquire`, `POST /forks/{id}/release` (paramètre `philosopherId`) |
| Superviseur | `POST /forks/acquire-both-unsafe`, `acquire-both`, `release-both` (paramètres `philosopherId`, `left`, `right`) |

## Prérequis

- Java 17 et Maven pour l'exécution locale
- Docker et Docker Compose pour la pile complète avec Kafka

## Exécution dans IntelliJ IDEA

1. `File > Open`, puis choisir le dossier racine (celui du `pom.xml` parent).
2. Dans `File > Project Structure`, sélectionner un JDK 17.
3. Lancer `MonitorApplication`, puis `SupervisorApplication` (inutile pour la partie 1).
4. Dans `Run > Edit Configurations`, créer une configuration pour `PhilosopherApplication` et activer `Modify options > Allow multiple instances`.
5. La dupliquer pour chaque philosophe, avec dans **Program arguments** :

```
--server.port=8081 --philosopher.id=0 --philosopher.mode=SAFE_LOCK
```

Utiliser les ports 8081 à 8085 avec les identifiants 0 à 4.

## Exécution avec Maven

Toutes les commandes se lancent depuis le dossier racine, avec un terminal par service.

```bash
mvn clean compile

# Terminal 1
mvn -pl monitor-service spring-boot:run

# Terminal 2 (parties 2, 3.1 et 3.2)
mvn -pl supervisor-service spring-boot:run
```

Dans un troisième terminal, lancer les cinq philosophes en choisissant `MODE` :

```bash
MODE=SPOILED
for i in 0 1 2 3 4; do
  mvn -q -pl philosopher-service spring-boot:run -Dspring-boot.run.arguments="--server.port=$((8081+i)) --philosopher.id=$i --philosopher.mode=$MODE" &
done; wait
```

Le tableau de bord est sur http://localhost:8080.

Entre deux essais, arrêter les philosophes (`Ctrl+C`), puis redémarrer le moniteur et le superviseur. Sinon les anciennes horloges figent les états affichés et des fourchettes peuvent rester occupées.

### Partie 1 : philosophes gâtés

`MODE=SPOILED`. Les voisins peuvent manger en même temps.

### Partie 2 : superviseur naïf

`MODE=NAIVE_SUPERVISOR`. L'interblocage est rare avec les réglages par défaut. Pour le provoquer, ajouter aux arguments des philosophes :

```
--philosopher.min-delay-ms=1000 --philosopher.max-delay-ms=1000 --philosopher.pause-between-forks-ms=15000
```

`curl http://localhost:8090/forks` montre alors que chaque philosophe détient une fourchette et attend la suivante.

### Partie 3.1 : sans verrou

Lancer le superviseur avec un délai entre la vérification et la réservation :

```bash
mvn -pl supervisor-service spring-boot:run -Dspring-boot.run.arguments="--supervisor.unsafe.delay-ms=300"
```

Puis `MODE=UNSAFE_BOTH`. Le superviseur affiche des lignes `CONDITION DE COURSE`.

### Partie 3.2 : avec verrou

`MODE=SAFE_LOCK`. Les deux fourchettes sont réservées de façon atomique : pas de double attribution ni d'interblocage. La famine reste en revanche possible en théorie.

## Observer les failles avec curl

Superviseur lancé, philosophes arrêtés.

**Interblocage (partie 2)** : chacun prend sa fourchette gauche.

```bash
curl -X POST http://localhost:8090/forks/reset
for i in 0 1 2 3 4; do curl -X POST "http://localhost:8090/forks/$i/acquire?philosopherId=$i"; echo; done
curl http://localhost:8090/forks/1/available   # false : P0 ne peut pas obtenir sa fourchette droite
curl http://localhost:8090/forks
```

**Condition de course (partie 3.1)** : superviseur lancé avec `--supervisor.unsafe.delay-ms=300`. P0 et P1 partagent la fourchette 1.

```bash
curl -X POST http://localhost:8090/forks/reset
curl -X POST "http://localhost:8090/forks/acquire-both-unsafe?philosopherId=0&left=0&right=1" &
curl -X POST "http://localhost:8090/forks/acquire-both-unsafe?philosopherId=1&left=1&right=2" &
wait    # les deux réponses valent true
```

**Correction par verrou (partie 3.2)** :

```bash
curl -X POST http://localhost:8090/forks/reset
curl -X POST "http://localhost:8090/forks/acquire-both?philosopherId=0&left=0&right=1" &
curl -X POST "http://localhost:8090/forks/acquire-both?philosopherId=1&left=1&right=2" &
wait    # une seule réponse vaut true
```

## Exécution avec Docker et Kafka

Arrêter d'abord les services lancés localement, qui occupent les mêmes ports. Selon l'installation, les commandes Docker demandent `sudo`.

```bash
docker compose up --build
```

La pile contient Kafka, le moniteur, le superviseur et cinq philosophes. Le tableau de bord est sur http://localhost:8080. Les événements passent par le topic `philosopher-events`.

Pour changer de mode (défaut : `SAFE_LOCK`) :

```bash
PHILOSOPHER_MODE=NAIVE_SUPERVISOR docker compose up
```

Avec `sudo`, placer la variable après : `sudo PHILOSOPHER_MODE=NAIVE_SUPERVISOR docker compose up`.

### Persistance des messages

```bash
docker compose stop monitor-service
# attendre une vingtaine de secondes
docker compose start monitor-service
docker compose logs -f monitor-service
```

Au redémarrage, le moniteur consomme les événements produits pendant son arrêt (lignes `Message Kafka consommé`, horodatées en UTC). L'état antérieur, gardé en mémoire, est perdu : le compteur de repas repart de zéro.

### Arrêt

```bash
docker compose down
```

### Kafka avec les services lancés hors Docker

```bash
docker compose up kafka
```

Puis ajouter `--app.kafka.enabled=true` aux arguments du moniteur et des philosophes (broker : `localhost:9092`).

Lucien BOYER
Jean-Luc Maslanka
Clément Beringer
Jude Owona Assoumou
