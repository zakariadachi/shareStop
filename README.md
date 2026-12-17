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

---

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
```bash
./mvnw clean test
```

### 3. Collection Postman
Importer [Covoiturage_JWT_Security.postman_collection.json](Covoiturage_JWT_Security.postman_collection.json) et [Covoiturage_API_Local.postman_environment.json](Covoiturage_API_Local.postman_environment.json).
