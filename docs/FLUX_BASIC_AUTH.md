# Flux d'Authentification Basic Auth & Diagramme UML

## 1. Flux complet Basic Auth à travers la `SecurityFilterChain`

Dans la plateforme de covoiturage, toute requête vers une route protégée (ex: `GET /api/conducteurs`) traverse la chaîne configurée dans `SecurityConfig` :

```mermaid
sequenceDiagram
    autonumber
    participant C as Client (Postman / cURL)
    participant DFP as DelegatingFilterProxy / FilterChainProxy
    participant BAF as BasicAuthenticationFilter
    participant PM as AuthenticationManager (ProviderManager)
    participant DAP as DaoAuthenticationProvider
    participant UDS as CustomUserDetailsService
    participant Repo as UtilisateurRepository (PostgreSQL)
    participant BC as BCryptPasswordEncoder
    participant AF as AuthorizationFilter
    participant Ctrl as ConducteurController

    C->>DFP: GET /api/conducteurs + Authorization: Basic base64(email:password)
    DFP->>BAF: Passage dans SecurityFilterChain (CSRF désactivé, STATELESS)
    alt Header Authorization absent ou malformé
        BAF->>AF: SecurityContext vide (Anonymous)
        AF-->>C: 401 Unauthorized
    else Header Basic présent
        BAF->>PM: UsernamePasswordAuthenticationToken(email, rawPassword)
        PM->>DAP: authenticate(token)
        DAP->>UDS: loadUserByUsername(email)
        UDS->>Repo: findByEmail(email)
        alt Email inexistant
            Repo-->>UDS: Optional.empty()
            UDS-->>DAP: UsernameNotFoundException
            DAP-->>BAF: AuthenticationException
            BAF-->>C: 401 Unauthorized
        else Utilisateur trouvé
            Repo-->>UDS: Utilisateur(email, bcryptHash, role)
            UDS-->>DAP: UserDetails(email, bcryptHash, ROLE_CONDUCTEUR/PASSAGER)
            DAP->>BC: matches(rawPassword, bcryptHash)
            alt Mot de passe incorrect
                BC-->>DAP: false
                DAP-->>BAF: BadCredentialsException
                BAF-->>C: 401 Unauthorized
            else Mot de passe valide
                BC-->>DAP: true
                DAP-->>PM: Authentication (authenticated = true)
                PM-->>BAF: Authentication
                BAF->>BAF: Stocke Authentication dans SecurityContextHolder
                BAF->>AF: Poursuit la chaîne
                AF->>Ctrl: Autorisé (.authenticated()) -> exécution endpoint
                Ctrl-->>C: 200 OK + JSON
            end
        end
    end
```

---

## 2. Diagramme de classes UML (Entité `Utilisateur` intégrée)

```mermaid
classDiagram
    class Utilisateur {
        -Long id
        -String email
        -String password
        -Role role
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
    Utilisateur "0..1" -- "0..1" Conducteur : conducteur_id
    Utilisateur "0..1" -- "0..1" Passager : passager_id
    Conducteur "1" -- "*" Vehicule : possède
    Conducteur "1" -- "*" Trajet : publie
    Vehicule "1" -- "*" Trajet : utilisé dans
    Trajet "1" *-- "2..*" PointArret : contient
    Passager "1" -- "*" Reservation : effectue
    Trajet "1" -- "*" Reservation : concerne
```
