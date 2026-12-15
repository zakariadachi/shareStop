# Authentification JWT (Access Token & Refresh Token) et UML

## 1. Structure d'un JWT (JSON Web Token)

Un JWT est composé de **3 parties** séparées par des points (`xxxxx.yyyyy.zzzzz`) :

1. **Header (En-tête)** — encodé en Base64Url :
   ```json
   {
     "alg": "HS256",
     "typ": "JWT"
   }
   ```
2. **Payload (Données / Claims)** — encodé en Base64Url :
   - `sub` (Subject) : email de l'utilisateur (ex: `hamid@test.ma`)
   - `role` : autorité (`ROLE_CONDUCTEUR` ou `ROLE_PASSAGER`)
   - `iat` (Issued At) : date de création
   - `exp` (Expiration) : date d'expiration (15 minutes = `900000 ms`)
3. **Signature** :
   - Calculée avec HMAC-SHA256 à l'aide de la clé secrète (`jwt.secret`) :
     `HMACSHA256(base64UrlEncode(header) + "." + base64UrlEncode(payload), secret)`
   - Garantit que le token n'a pas été falsifié.

---

## 2. Rôle du `JwtAuthenticationFilter` dans la `SecurityFilterChain`

- Hérite de `OncePerRequestFilter` et est inséré **avant** `UsernamePasswordAuthenticationFilter`.
- Lit le header HTTP `Authorization: Bearer <accessToken>`.
- Extrait l'email (`sub`) et valide la signature ainsi que l'expiration via `JwtService`.
- Charge le `UserDetails` via `CustomUserDetailsService` et vérifie l'état du compte.
- Place l'objet `UsernamePasswordAuthenticationToken` (avec `ROLE_CONDUCTEUR` / `ROLE_PASSAGER`) dans `SecurityContextHolder`.
- En cas de token invalide ou expiré, vide le `SecurityContextHolder`, laissant `AuthenticationEntryPoint` renvoyer **401 Unauthorized**.

---

## 3. Différence entre Basic Auth et JWT

| Critère | Basic Auth | JWT (Access + Refresh Token) |
|---|---|---|
| **Header HTTP** | `Authorization: Basic base64(email:password)` | `Authorization: Bearer <JWT>` |
| **Exposition du mot de passe** | Envoyé à **chaque requête** | Envoyé **uniquement lors du login** |
| **Expiration** | Aucune expiration native | Courte pour l'Access Token (15 min), longue pour le Refresh Token (7 jours) |
| **Révocation / Logout** | Impossible nativement | Possible via révocation du `RefreshToken` en base |
| **Vérification** | Requête DB + BCrypt à chaque appel | Vérification cryptographique de la signature + claims |

---

## 4. Flux complet : Login, Accès protégé, Refresh (avec rotation) et Logout

```mermaid
sequenceDiagram
    autonumber
    participant C as Client (Postman / App)
    participant F as JwtAuthenticationFilter
    participant AC as AuthController / AuthServiceImpl
    participant AM as AuthenticationManager
    participant JS as JwtService
    participant DB as PostgreSQL (utilisateurs, refresh_tokens)
    participant API as Controller Protégé

    rect rgb(235, 245, 255)
        Note over C,DB: 1. Login (POST /api/auth/login)
        C->>AC: email + password
        AC->>AM: authenticate(email, password)
        AM->>DB: Vérifie email + hash BCrypt
        AC->>JS: generateToken(userDetails) -> Access Token (15 min)
        AC->>DB: Stocke Refresh Token hashé SHA-256 (7 jours, revoked=false)
        AC-->>C: 200 OK { accessToken, refreshToken, tokenType: "Bearer" }
    end

    rect rgb(235, 255, 240)
        Note over C,API: 2. Accès à un endpoint protégé
        C->>F: GET /api/conducteurs + Authorization: Bearer <accessToken>
        F->>JS: Vérifie signature, expiration, username
        F->>API: SecurityContext rempli -> contrôle rôle & ownership
        API-->>C: 200 OK (ou 401 si invalide/expiré, 403 si rôle/ownership refusé)
    end

    rect rgb(255, 248, 230)
        Note over C,DB: 3. Renouvellement avec rotation (POST /api/auth/refresh)
        C->>AC: { refreshToken }
        AC->>DB: Recherche par token_hash (verrou pessimiste)
        AC->>DB: Vérifie !revoked et !expired (sinon 401)
        AC->>DB: Ancien Refresh Token -> revoked = true
        AC->>DB: Crée nouveau Refresh Token hashé
        AC->>JS: Génère nouvel Access Token
        AC-->>C: 200 OK { newAccessToken, newRefreshToken, "Bearer" }
    end

    rect rgb(255, 235, 235)
        Note over C,DB: 4. Logout (POST /api/auth/logout)
        C->>AC: { refreshToken }
        AC->>DB: revoked = true
        AC-->>C: 204 No Content
    end
```

---

## 5. Diagramme de classes UML mis à jour (`RefreshToken`)

```mermaid
classDiagram
    class Utilisateur {
        -Long id
        -String email
        -String password
        -Role role
    }

    class RefreshToken {
        -Long id
        -String tokenHash
        -Instant expirationDate
        -boolean revoked
    }

    class Role {
        <<enumeration>>
        CONDUCTEUR
        PASSAGER
    }

    class Conducteur {
        -Long id
        -String nom
        -String prenom
        -String telephone
        -String numeroPermis
    }

    class Passager {
        -Long id
        -String nom
        -String prenom
        -String telephone
    }

    class Vehicule {
        -Long id
        -String marque
        -String modele
        -String immatriculation
        -String couleur
        -Integer capaciteMaximale
    }

    class Trajet {
        -Long id
        -Integer placesProposees
        -StatutTrajet statut
    }

    class PointArret {
        -Long id
        -String ville
        -LocalDateTime heurePassage
        -BigDecimal prixDepuisDepart
        -Integer ordre
    }

    class Reservation {
        -Long id
        -Integer nombrePlaces
        -BigDecimal montantTotal
        -LocalDateTime dateReservation
        -StatutReservation statut
    }

    Utilisateur --> Role : role
    Utilisateur "1" -- "*" RefreshToken : possède
    Utilisateur "0..1" -- "0..1" Conducteur : conducteur_id
    Utilisateur "0..1" -- "0..1" Passager : passager_id
    Conducteur "1" -- "*" Vehicule : possède
    Conducteur "1" -- "*" Trajet : publie
    Vehicule "1" -- "*" Trajet : utilisé dans
    Trajet "1" *-- "2..*" PointArret : contient
    Passager "1" -- "*" Reservation : effectue
    Trajet "1" -- "*" Reservation : concerne
```
