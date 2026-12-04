# Plateforme de Covoiturage Multi-Étapes

Application backend développée avec **Java 17** et **Spring Boot 4**, permettant la gestion complète d'une plateforme de covoiturage multi-étapes sécurisée avec **Spring Security (HTTP Basic Authentication & BCrypt)**.

---

## 🚀 Technologies utilisées

- **Langage & Framework** : Java 17, Spring Boot 4.1.2
- **Sécurité** : Spring Security, HTTP Basic Authentication, `BCryptPasswordEncoder`
- **Accès aux données** : Spring Data JPA, Hibernate ORM
- **Base de données** : PostgreSQL (Production), H2 Database (Tests)
- **Migrations SQL** : Liquibase (`001` à `007-create-utilisateur.yaml`)
- **Mapping & Modèles** : MapStruct 1.6.3, Java Records, Lombok
- **Validation** : Jakarta Bean Validation
- **Documentation API** : SpringDoc OpenAPI 3.1.1 (Swagger UI)
- **Tests** : JUnit 5, Mockito, AssertJ, MockMvc, Postman

---

## 🔐 Authentification et Sécurité (Spring Security)

### Rôle des composants de sécurité
- **`SecurityConfig`** : Définit le bean `SecurityFilterChain` en mode `STATELESS`, désactive CSRF (API REST sans session), active `httpBasic()`, déclare `BCryptPasswordEncoder` et `DaoAuthenticationProvider`.
- **`CustomUserDetailsService`** : Implémente `UserDetailsService` et charge l'utilisateur depuis PostgreSQL via `UtilisateurRepository.findByEmail(email)` en mappant son rôle (`ROLE_CONDUCTEUR` / `ROLE_PASSAGER`).
- **`Utilisateur` & `Role`** : Entité centrale portant `email` (unique), `password` (hashé BCrypt) et `role` (`CONDUCTEUR` ou `PASSAGER`), liée en `@OneToOne` à `Conducteur` ou `Passager`.
- **`AuthController` & `AuthServiceImpl`** : Exposent l'inscription publique, valident les données, vérifient l'unicité de l'email (`409 Conflict`), hashent le mot de passe avec BCrypt et attribuent automatiquement le rôle côté backend.

### Routes publiques vs Routes protégées

| Catégorie | Endpoints | Accès |
|---|---|---|
| **Authentification** | `POST /api/auth/register/conducteur`, `POST /api/auth/register/passager` | Public (`permitAll`) |
| **Documentation** | `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**` | Public (`permitAll`) |
| **Conducteurs** | `/api/conducteurs/**` | Authentifié (Basic Auth) |
| **Passagers** | `/api/passagers/**` | Authentifié (Basic Auth) |
| **Véhicules** | `/api/vehicules/**` | Authentifié (Basic Auth) |
| **Trajets & Recherche** | `/api/trajets/**` | Authentifié (Basic Auth) |
| **Réservations** | `/api/reservations/**` | Authentifié (Basic Auth) |

> **Note :** Les anciens endpoints `POST /api/conducteurs` et `POST /api/passagers` ont été remplacés par `/api/auth/register/conducteur` et `/api/auth/register/passager`.

---

## 📚 Documentation détaillée

- [Dossier théorique complet Spring Security](docs/DOSSIER_SPRING_SECURITY.md)
- [Flux complet Basic Auth & Diagramme de classes UML](docs/FLUX_BASIC_AUTH.md)
- **Swagger UI** (une fois démarré) : [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

---

## 🛠️ Installation et Démarrage

```bash
./mvnw clean spring-boot:run
```

L'application démarre sur `http://localhost:8080`.

---

## 🧪 Tests avec cURL, Maven et Postman

### 1. Exemples cURL

**Inscription d'un conducteur (Public - 201 Created) :**
```bash
curl -X POST http://localhost:8080/api/auth/register/conducteur \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Alami",
    "prenom": "Hamid",
    "email": "hamid@test.ma",
    "password": "Password123!",
    "telephone": "0612345678",
    "numeroPermis": "PERM-1001"
  }'
```

**Inscription d'un passager (Public - 201 Created) :**
```bash
curl -X POST http://localhost:8080/api/auth/register/passager \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Bennani",
    "prenom": "Salma",
    "email": "salma@test.ma",
    "password": "Password123!",
    "telephone": "0698765432"
  }'
```

**Appel d'un endpoint protégé sans authentification (401 Unauthorized) :**
```bash
curl -i http://localhost:8080/api/conducteurs
```

**Appel d'un endpoint protégé avec Basic Auth valide (200 OK) :**
```bash
curl -i -u hamid@test.ma:Password123! http://localhost:8080/api/conducteurs
```

### 2. Tests automatisés Maven (JUnit 5, Mockito, MockMvc)
```bash
./mvnw clean test
```

### 3. Tests Postman
- **Collection Sécurité & Basic Auth (Scénarios 1 à 8)** : `Covoiturage_Security_BasicAuth.postman_collection.json`
- **Environnement local** : `Covoiturage_API_Local.postman_environment.json`
- **Collection métier complète** : `Covoiturage_API_Complete_Tests.postman_collection.json` (voir [README_POSTMAN.md](README_POSTMAN.md))
