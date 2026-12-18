# Plateforme de Covoiturage Multi-Étapes

[![CI](https://github.com/zakariadachi/shareStop/actions/workflows/ci.yml/badge.svg)](https://github.com/zakariadachi/shareStop/actions/workflows/ci.yml)

Application backend développée avec **Java 25** et **Spring Boot 4**, sécurisée avec **Spring Security (JWT Access Token + Refresh Token avec rotation)**, contrôle d'accès par **rôles et ownership**, et observabilité centralisée avec **Elasticsearch, Logstash et Kibana**.

---

## 🚀 Technologies utilisées

- **Langage & Framework** : Java 25, Spring Boot 4.1.2
- **Sécurité** : Spring Security, JWT (`jjwt 0.12.6`), `BCryptPasswordEncoder`, Refresh Token SHA-256 avec rotation
- **Accès aux données** : Spring Data JPA, Hibernate ORM, PostgreSQL (Prod), H2 (Tests)
- **Migrations SQL** : Liquibase (`001` à `008-create-refresh-token.yaml`)
- **Observabilité** : SLF4J + MDC + `logstash-logback-encoder` → Elasticsearch & Kibana
- **Documentation API** : SpringDoc OpenAPI 3.1.1 (Swagger UI)
- **Tests** : JUnit 5, Mockito, AssertJ, `@SpringBootTest` + `MockMvc`, Postman

---

## 🔐 Authentification JWT, Rôles et Ownership

### Mécanisme JWT
- API **stateless** (`SessionCreationPolicy.STATELESS`, CSRF désactivé).
- **Access Token** (durée courte : `15 min`, header `Authorization: Bearer <token>`) contenant l'identité et le rôle (`ROLE_CONDUCTEUR` / `ROLE_PASSAGER`).
- **Refresh Token** (durée longue : `7 jours`, stocké hashé en SHA-256 dans `refresh_tokens`) avec **rotation obligatoire** à chaque `/api/auth/refresh` et révocation via `/api/auth/logout`.

### Matrice des routes et rôles autorisés

| Endpoint | Méthode | Accès / Rôle | Ownership |
|---|---|---|---|
| `/api/auth/register/conducteur`, `/api/auth/register/passager` | `POST` | Public | - |
| `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout` | `POST` | Public | - |
| `/swagger-ui/**`, `/v3/api-docs/**` | `GET` | Public | - |
| `/api/conducteurs`, `/api/conducteurs/{id}`, `/api/conducteurs/recherche` | `GET` | `CONDUCTEUR`, `PASSAGER` | - |
| `/api/conducteurs/{id}` | `PUT` | `CONDUCTEUR` | Son propre profil |
| `/api/passagers`, `/api/passagers/{id}`, `/api/passagers/email/{email}` | `GET` | `CONDUCTEUR`, `PASSAGER` | - |
| `/api/passagers/{id}` | `PUT` | `PASSAGER` | Son propre profil |
| `/api/vehicules/**` | `POST`, `GET`, `PUT`, `DELETE` | `CONDUCTEUR` | Ses propres véhicules |
| `/api/trajets`, `/api/trajets/{id}/terminer`, `/api/trajets/{id}/annuler` | `POST` | `CONDUCTEUR` | Ses propres trajets |
| `/api/trajets/{id}`, `/api/trajets/recherche` | `GET` | `CONDUCTEUR`, `PASSAGER` | - |
| `/api/reservations`, `/api/reservations/{id}/annuler/{passagerId}`, `/api/reservations/passager/{passagerId}` | `POST`, `GET` | `PASSAGER` | Ses propres réservations |
| `/api/reservations/conducteur/{conducteurId}` | `GET` | `CONDUCTEUR` | Ses propres trajets |
| `/api/reservations/{id}` | `GET` | `CONDUCTEUR`, `PASSAGER` | Passager de la réservation ou conducteur du trajet |
| `/api/paiements/**` | `POST`, `GET` | `PASSAGER` | Ses propres réservations et paiements |

---

## Module Paiement

Le passager peut enregistrer le paiement d’une réservation confirmée, consulter son historique et demander un remboursement après annulation. Le module accepte deux modes, `CARTE` et `ESPECES`. Il enregistre le paiement au statut `PAYE`, puis le passe à `REMBOURSE` si la demande de remboursement est acceptée.

### Architecture

Le [module paiement](src/main/java/ma/youcode/covoiturage/paiement) regroupe ses propres couches applicatives.

| Couche | Responsabilité |
|---|---|
| Controller | `PaiementController` expose les routes REST, vérifie le rôle et déclenche la validation des requêtes. |
| Service | `PaiementServiceImpl` implémente `PaiementService`, applique les règles métier et gère les transactions. |
| Repository | `PaiementRepository` vérifie l’existence d’un paiement et recherche les paiements par identifiants de réservation. |
| Entity | `Paiement` conserve le montant, le mode, le statut et les dates. La contrainte unique sur `reservation_id` limite chaque réservation à un paiement. |
| DTO | `PaiementRequest` définit les champs acceptés en entrée et `PaiementResponse` les données renvoyées au client. |
| Mapper | `PaiementMapper` convertit l’entité en `PaiementResponse` avec MapStruct. |

Le module communique avec les autres modules par leurs services, leurs DTO et des identifiants. `CurrentUserService` fournit l’identifiant du passager connecté. `ReservationService` retourne les données de réservation via `ReservationResponseDTO`. L’entité `Paiement` conserve uniquement `reservationId` pour ce lien, sans association JPA directe avec `Reservation`.

### API REST

Les quatre routes exigent le rôle `PASSAGER` et un JWT d’accès dans l’en-tête `Authorization: Bearer <ACCESS_TOKEN>`. Elles renvoient `401` si l’authentification manque ou est invalide et `403` si le rôle est insuffisant ou si la ressource appartient à un autre passager.

Les exemples suivent le scénario à 160 DH de [PaiementIntegrationTest](src/test/java/ma/youcode/covoiturage/paiement/PaiementIntegrationTest.java). Les identifiants et les dates sont illustratifs.

#### 1. Payer une réservation — `POST /api/paiements`

Seul le propriétaire d’une réservation `CONFIRMEE` peut la payer. Le serveur reprend le montant total de la réservation et l’arrondit à deux décimales avec `HALF_UP`. Le client fournit uniquement les deux champs obligatoires `reservationId` (entier) et `mode` (`CARTE` ou `ESPECES`) dans un corps `application/json`.

```json
{
  "reservationId": 42,
  "mode": "CARTE"
}
```

Réponse `201 Created` — conserver le champ `id` pour consulter ou rembourser ce paiement.

```json
{
  "id": 7,
  "reservationId": 42,
  "montant": 160.00,
  "mode": "CARTE",
  "statut": "PAYE",
  "datePaiement": "2026-12-18T09:30:00",
  "dateRemboursement": null
}
```

Outre les erreurs d’accès communes, l’API renvoie `400` si un champ obligatoire manque, `404` si la réservation est introuvable et `409` si elle n’est pas confirmée ou a déjà été payée.

#### 2. Consulter un paiement — `GET /api/paiements/{id}`

Le propriétaire peut consulter son paiement en fournissant son identifiant de paiement dans le chemin. Par exemple, `GET /api/paiements/7` ne nécessite aucun corps et renvoie `200 OK` avec les données suivantes avant remboursement.

```json
{
  "id": 7,
  "reservationId": 42,
  "montant": 160.00,
  "mode": "CARTE",
  "statut": "PAYE",
  "datePaiement": "2026-12-18T09:30:00",
  "dateRemboursement": null
}
```

L’API renvoie `404` si le paiement est introuvable.

#### 3. Consulter son historique — `GET /api/paiements/mes-paiements`

Le serveur sélectionne les paiements du passager connecté. Aucun corps ni identifiant de passager n’est nécessaire. Les paramètres de requête sont facultatifs.

| Paramètre | Utilisation |
|---|---|
| `page` | Numéro de page à partir de `0` (première page par défaut). |
| `size` | Nombre de paiements par page, `10` par défaut. |
| `sort` | Champ et sens du tri, par exemple `datePaiement,desc` pour les plus récents en premier. |

Extrait de la réponse `200 OK` pour `GET /api/paiements/mes-paiements?page=0&size=10&sort=datePaiement,desc` — une page vide renvoie également `200` avec `content: []`.

```json
{
  "content": [
    {
      "id": 7,
      "reservationId": 42,
      "montant": 160.00,
      "mode": "CARTE",
      "statut": "PAYE",
      "datePaiement": "2026-12-18T09:30:00",
      "dateRemboursement": null
    }
  ],
  "number": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

#### 4. Rembourser un paiement — `POST /api/paiements/{id}/remboursement`

Le propriétaire doit d’abord annuler la réservation. Dès qu’elle est `ANNULEE`, il peut demander le remboursement du paiement `PAYE` en passant l’identifiant du paiement dans le chemin, sans corps de requête.

Réponse `200 OK` pour `POST /api/paiements/7/remboursement` après annulation de la réservation 42.

```json
{
  "id": 7,
  "reservationId": 42,
  "montant": 160.00,
  "mode": "CARTE",
  "statut": "REMBOURSE",
  "datePaiement": "2026-12-18T09:30:00",
  "dateRemboursement": "2026-12-18T10:15:00"
}
```

L’API renvoie `404` si le paiement est introuvable et `409` si la réservation n’est pas annulée ou si le paiement a déjà été remboursé.

## 📚 Documentation détaillée

- [Flux JWT, structure, différence Basic Auth vs JWT & UML](docs/FLUX_JWT.md)
- [Observabilité Elasticsearch & Kibana](docs/OBSERVABILITE_ELK.md)
- [Dossier théorique Spring Security](docs/DOSSIER_SPRING_SECURITY.md)
- **Swagger UI** : [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

---

## 🛠️ Démarrage (Docker Compose + Application)

```bash
docker compose up -d --build
```

Au premier lancement, si `.env` est absent, copiez `.env.example` vers `.env` et renseignez les trois valeurs avant de lancer la commande. Choisissez un mot de passe unique et générez JWT_SECRET avec `openssl rand -base64 32`. Conservez les identifiants du volume existant. Modifier le fichier seul ne change pas le mot de passe du rôle PostgreSQL.

Docker construit le JAR avec le wrapper Maven et le JDK 25. Seuls le JRE et le JAR sont nécessaires à l’exécution. Le premier build nécessite un accès Internet. Les tests se lancent séparément avec `./mvnw test` ou `.\mvnw.cmd test` sous Windows avec un JDK 25.

Pour activer les journaux centralisés, lancez `docker compose --profile elk up -d --build`. Pour arrêter uniquement ELK, utilisez `docker compose --profile elk stop kibana logstash elasticsearch`. Le profil ne coupe pas les services déjà démarrés. Évitez `down -v` qui supprime les volumes.

- API : `http://localhost:8080`
- Elasticsearch : `http://localhost:9200`
- Kibana : `http://localhost:5601`

---

## CI/CD avec GitHub Actions

Le [workflow CI](.github/workflows/ci.yml) lance `./mvnw -B -ntp clean verify` sous Java 25 à chaque push et pour les pull requests vers toutes les branches. Maven compile le projet, exécute les tests et vérifie le seuil JaCoCo existant de 81 % sur le module paiement.

Seul un push sur `main` après réussite du job `build` déclenche `publish`. Docker Buildx construit l’image depuis la racine du dépôt. Docker Hub reçoit deux tags pour la même image, `<utilisateur>/sharestop:latest` et `<utilisateur>/sharestop:<SHA complet du commit>`.

Avant la première publication, préparez le dépôt Docker Hub `sharestop`. Dans GitHub, ouvrez **Settings → Secrets and variables → Actions → New repository secret** et créez deux secrets.

- `DOCKERHUB_USERNAME` contient le nom du compte Docker Hub propriétaire du dépôt.
- `DOCKERHUB_TOKEN` contient un jeton Docker Hub autorisé à lire et écrire dans ce dépôt.

Seul le job de publication utilise ces secrets. Les tests utilisent H2 et ne nécessitent aucun fichier `.env`.

## 🧪 Tests

### 1. Exemples cURL
```bash
# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"hamid@test.ma","password":"Password123!"}'

# Accès endpoint protégé avec Access Token
curl -i -H "Authorization: Bearer <ACCESS_TOKEN>" http://localhost:8080/api/conducteurs

# Refresh Token (avec rotation)
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<REFRESH_TOKEN>"}'

# Logout (révocation)
curl -X POST http://localhost:8080/api/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<REFRESH_TOKEN>"}'
```

### 2. Tests automatisés Maven

Lors de l’audit du 18 décembre 2026 (commit `76052b1`), **65 tests automatisés ont réussi**, dont **32 spécifiques au paiement** (11 pour le contrôleur, 15 pour le service, 4 pour le dépôt et 2 d’intégration). Aucun échec, aucune erreur et aucun test ignoré.

Pour reproduire la vérification complète avec le JDK 25, exécutez la commande adaptée à votre système depuis la racine du projet.

```powershell
.\mvnw.cmd -B -ntp clean verify
```

```bash
./mvnw -B -ntp clean verify
```

### 3. Collection Postman
Importer la [collection Postman de sécurité JWT](Covoiturage_JWT_Security.postman_collection.json).
