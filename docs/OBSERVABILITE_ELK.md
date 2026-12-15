# Observabilité avec Elasticsearch, Logstash et Kibana (ELK)

## 1. Architecture mise en place

- **Spring Boot + Logback (`logstash-logback-encoder`)** : écrit les logs structurés au format JSON dans `logs/covoiturage.log` (`src/main/resources/logback-spring.xml`).
- **ObservabilityFilter + MDC** : enrichit automatiquement chaque log avec les champs obligatoires :
  - `@timestamp` (date)
  - `level` (niveau : `INFO`, `WARN`, `ERROR`)
  - `environment` (profil actif, ex: `dev`)
  - `user` (email de l'utilisateur authentifié ou `anonymous`)
  - `role` (`CONDUCTEUR`, `PASSAGER` ou `NONE`)
  - `endpoint` (méthode + URI, ex: `POST /api/reservations`)
  - `httpStatus` (code HTTP retourné : `200`, `201`, `401`, `403`, `409`, etc.)
  - `businessId` (identifiant métier : `trajet-<id>`, `reservation-<id>`)
- **Logstash** : lit `logs/covoiturage.log` et indexe automatiquement chaque ligne dans Elasticsearch sous `covoiturage-logs-YYYY.MM.DD`.
- **Kibana** : interface de visualisation et de recherche sur `http://localhost:5601`.

**Règles de sécurité :** Aucun mot de passe, aucun header `Authorization`, aucun Access Token ni Refresh Token n'est jamais écrit dans les logs.

---

## 2. Démarrage de la stack Docker

```bash
docker compose up -d
```

Services démarrés :
- **PostgreSQL** : `localhost:5434`
- **Elasticsearch** : `http://localhost:9200`
- **Kibana** : `http://localhost:5601`
- **Logstash** : collecte automatique depuis `./logs/covoiturage.log`

---

## 3. Configuration dans Kibana

1. Ouvrir `http://localhost:5601`.
2. Aller dans **Stack Management → Data Views → Create data view**.
3. Saisir le pattern d'index : `covoiturage-logs-*` et sélectionner `@timestamp` comme champ temporel.
4. Ouvrir **Analytics → Discover** pour explorer les logs en temps réel.

---

## 4. Exemples de requêtes KQL (Cas d'usage)

- **Analyser les erreurs de sécurité 401 et 403 :**
  ```kql
  httpStatus: ("401" OR "403")
  ```
- **Suivre le cycle de vie complet d'une réservation (création → consultation → annulation) :**
  ```kql
  businessId: "reservation-1"
  ```
- **Diagnostiquer les erreurs métier 409 (trajet complet, délai 24h dépassé) :**
  ```kql
  httpStatus: "409" AND level: "WARN"
  ```
- **Filtrer toutes les actions d'un utilisateur donné :**
  ```kql
  user: "hamid@test.ma"
  ```
