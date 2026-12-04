# Dossier Théorique : Spring Security et Basic Auth

**Contexte :** Plateforme de covoiturage multi-étapes (Spring Boot, Spring Data JPA, PostgreSQL).  
Ce dossier présente les fondations théoriques de la sécurité Web, l'architecture moderne de Spring Security (Spring 6+ / Boot 4), la configuration stateless, l'authentification **HTTP Basic**, ainsi que les mécanismes **CSRF, CORS, Sessions et Form Login**.

---

## A - Sécurité Web et concepts de base

### 1. Authentification vs Autorisation
- **Authentification (*Authentication*)** : Vérifier **qui** est l'utilisateur (« Prouvez votre identité »).  
  *Exemple covoiturage :* Hamid envoie son email `hamid@test.ma` et son mot de passe via HTTP Basic ; le backend vérifie que le hash BCrypt correspond en base.
- **Autorisation (*Authorization*)** : Vérifier **ce que** l'utilisateur authentifié a le droit de faire (« Avez-vous la permission ? »).  
  *Exemple covoiturage :* L'utilisateur possède le rôle `ROLE_CONDUCTEUR` ou `ROLE_PASSAGER` et ne peut annuler que ses propres trajets/réservations.

### 2. Attaques Web courantes
| Attaque | Principe | Impact sur une API | Protection |
|---|---|---|---|
| **Brute Force** | Essai automatisé de milliers de mots de passe. | Compromission d'un compte conducteur/passager. | Mots de passe forts (≥ 8 car.), hachage lent (BCrypt), rate-limiting. |
| **XSS (Cross-Site Scripting)** | Injection de JavaScript malveillant affiché dans le navigateur d'un autre utilisateur. | Vol de tokens/identifiants stockés côté client. | Échappement des sorties, validation des entrées, `HttpOnly` sur cookies. |
| **CSRF (Cross-Site Request Forgery)** | Un site tiers force le navigateur authentifié (via cookie de session) à exécuter une requête non désirée. | Réservation ou annulation à l'insu de l'utilisateur. | Jeton CSRF pour les apps à session ; inutile en API REST stateless sans cookies. |
| **Session Fixation** | L'attaquant impose un `JSESSIONID` connu avant la connexion, puis réutilise la session après login. | Usurpation de session. | Régénération de l'ID de session au login (`changeSessionId`), ou mode `STATELESS`. |
| **Vol de session (Session Hijacking)** | Interception du cookie de session sur un réseau non chiffré ou via XSS. | Accès complet au compte. | HTTPS obligatoire, cookies `Secure` + `HttpOnly` + `SameSite`. |

### 3. Importance de HTTPS
HTTP transmet les en-têtes (dont `Authorization: Basic ...`) et le corps des requêtes en **texte clair** sur le réseau. **HTTPS** (TLS) chiffre intégralement le canal entre le client et le serveur, garantissant :
1. **Confidentialité** (personne sur le réseau ne peut lire les identifiants).
2. **Intégrité** (les requêtes ne sont pas modifiées en transit).
3. **Authenticité du serveur** (certificat TLS).

### 4. Principes de sécurité moderne
- **Defense in Depth (Défense en profondeur)** : Multiplier les couches de protection (HTTPS + validation DTO + Spring Security + règles métier côté service + contraintes SQL).
- **Moindre privilège (*Least Privilege*)** : N'accorder que les droits strictement nécessaires (toutes les routes sont protégées par défaut sauf `/api/auth/**` et Swagger).

### 5. Nécessité d'une sécurité Backend dans les APIs REST
La sécurité côté frontend (Angular/React/mobile) n'est qu'ergonomique : tout client HTTP (cURL, Postman, script) peut contourner l'interface et appeler directement `POST /api/trajets` ou `GET /api/conducteurs`. **Le backend est la seule frontière de confiance.**

---

## B - Architecture moderne de Spring Security (Spring 6+)

### Composants clés
- **`DelegatingFilterProxy`** : Pont entre le conteneur de servlets (Tomcat) et le contexte Spring. Il délègue le filtrage HTTP à un bean Spring.
- **`FilterChainProxy`** : Bean Spring qui contient la ou les `SecurityFilterChain` et exécute les filtres de sécurité dans un ordre précis.
- **`SecurityFilterChain`** : Chaîne ordonnée de filtres (ex: `CsrfFilter`, `BasicAuthenticationFilter`, `AuthorizationFilter`) appliquée aux requêtes entrantes.
- **`AuthenticationManager`** : Interface centrale (`ProviderManager`) qui coordonne l'authentification en déléguant aux `AuthenticationProvider`.
- **`AuthenticationProvider`** : Implémentation concrète de vérification. Dans notre projet : **`DaoAuthenticationProvider`**.
- **`UserDetailsService` & `UserDetails`** : Contrat de chargement d'un utilisateur par son identifiant (`CustomUserDetailsService.loadUserByUsername(email)` retourne un `UserDetails` contenant email, mot de passe BCrypt et authorities).
- **`PasswordEncoder`** : Contrat de hachage et vérification (`BCryptPasswordEncoder`).
- **`SecurityContext` & `SecurityContextHolder`** : Stocke l'objet `Authentication` de la requête courante (en `ThreadLocal` en mode `STATELESS`).
- **Différence `roles` vs `authorities`** :
  - Une *authority* est une permission brute (ex: `ROLE_CONDUCTEUR`, `TRAJET_WRITE`).
  - Un *role* est une authority préfixée par `ROLE_` : `.roles("CONDUCTEUR")` dans `User.builder()` génère l'authority `ROLE_CONDUCTEUR`.
- **Disparition de `WebSecurityConfigurerAdapter`** : Déprécié puis supprimé dans Spring Security 6. Il est remplacé par une configuration déclarative basée sur un bean `@Bean SecurityFilterChain` et des lambdas.

### Schéma du flux d'une requête sécurisée

```mermaid
flowchart LR
    Client["Client HTTP"] --> DFP["DelegatingFilterProxy"]
    DFP --> FCP["FilterChainProxy"]
    FCP --> SFC["SecurityFilterChain"]
    SFC --> BAF["BasicAuthenticationFilter"]
    BAF --> AM["AuthenticationManager"]
    AM --> DAP["DaoAuthenticationProvider"]
    DAP --> UDS["CustomUserDetailsService"]
    UDS --> DB[("PostgreSQL (utilisateurs)")]
    DAP --> PE["BCryptPasswordEncoder.matches()"]
    BAF --> SCH["SecurityContextHolder"]
    SFC --> AF["AuthorizationFilter"]
    AF --> Ctrl["Controller REST"]
```

---

## C - Configuration moderne et gestion des utilisateurs

### 1. Bean `SecurityFilterChain` et `HttpSecurity`
Dans `SecurityConfig.java` :
- `csrf(csrf -> csrf.disable())` : désactivé car l'API est stateless (pas de cookie de session).
- `sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))` : aucune session HTTP créée ou réutilisée.
- `authorizeHttpRequests(...)` :
  - `/api/auth/**`, `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**` → `.permitAll()`
  - `.anyRequest().authenticated()` → authentification obligatoire partout ailleurs.
- `httpBasic(basic -> {})` : active HTTP Basic Auth.
- `cors(...)` : peut être configuré si un frontend web d'un autre domaine consomme l'API.

### 2. Choix du `PasswordEncoder` : `BCryptPasswordEncoder`
- **Hachage irréversible + Salage automatique (*Salt*)** : chaque appel à `encode("Password123!")` génère un sel aléatoire différent (`$2a$10$...`), protégeant contre les *rainbow tables*.
- **Vérification** : `passwordEncoder.matches(rawPassword, encodedPassword)` extrait le sel du hash stocké et compare les empreintes.

### 3. Gestion des utilisateurs
- **`InMemoryUserDetailsManager`** : utile uniquement pour des prototypes rapides (utilisateurs en mémoire, non persistants).
- **`CustomUserDetailsService`** : implémentation utilisée dans notre plateforme pour charger dynamiquement les comptes depuis PostgreSQL via `UtilisateurRepository.findByEmail(email)`.

### 4. Bonnes pratiques appliquées
- Aucun mot de passe en clair en base (`AuthServiceImpl` appelle `passwordEncoder.encode(dto.password())` avant `save`).
- Aucun mot de passe dans `ConducteurResponseDTO` / `PassagerResponseDTO` ni dans les logs.
- Rôle (`CONDUCTEUR` ou `PASSAGER`) attribué exclusivement par le backend selon l'endpoint d'inscription.

### Pipeline de vérification des identifiants

```mermaid
sequenceDiagram
    participant F as BasicAuthenticationFilter
    participant P as DaoAuthenticationProvider
    participant S as CustomUserDetailsService
    participant E as BCryptPasswordEncoder
    participant DB as PostgreSQL

    F->>P: UsernamePasswordAuthenticationToken(email, rawPassword)
    P->>S: loadUserByUsername(email)
    S->>DB: findByEmail(email)
    DB-->>S: Utilisateur(email, bcryptHash, role)
    S-->>P: UserDetails(email, bcryptHash, ROLE_...)
    P->>E: matches(rawPassword, bcryptHash)
    E-->>P: true / false
    P-->>F: Authentication authentifiée (ou BadCredentialsException -> 401)
```

---

## D - Basic Auth : fonctionnement et sécurisation d'une API

### 1. Définition et format du header
HTTP Basic Authentication transmet les identifiants dans chaque requête HTTP via l'en-tête :
```http
Authorization: Basic <base64(email + ":" + password)>
```
*Exemple :* pour `hamid@test.ma:Password123!`, l'encodage Base64 donne :
```http
Authorization: Basic aGFtaWRAdGVzdC5tYTpQYXNzd29yZDEyMyE=
```

### 2. Encodage Base64 vs Chiffrement
- **Base64 est un encodage réversible**, pas un chiffrement : n'importe qui peut le décoder instantanément (`echo ... | base64 -d`).
- C'est pourquoi **Basic Auth ne doit jamais être utilisé en HTTP pur en production**, mais **uniquement via HTTPS**.

### 3. Rôle du `BasicAuthenticationFilter`
1. Intercepte la requête si l'en-tête `Authorization: Basic ...` est présent.
2. Décode la chaîne Base64 en `email` et `password`.
3. Appelle l'`AuthenticationManager` (`DaoAuthenticationProvider`).
4. En cas de succès, place l'`Authentication` dans le `SecurityContextHolder`.
5. En cas d'échec (ou d'absence d'identifiants sur une route protégée), renvoie `401 Unauthorized` avec l'en-tête `WWW-Authenticate: Basic realm="Realm"`.

### 4. Limites de Basic Auth en contexte professionnel moderne
- Identifiants envoyés à **chaque requête** (surface d'exposition accrue).
- Pas de mécanisme natif de déconnexion (*logout*), d'expiration de session, ni de révocation fine (sauf changer le mot de passe).
- Pas de support du SSO / MFA (d'où l'usage ultérieur de JWT / OAuth2 / OIDC en production).

### Schéma du header et du flux Basic Auth

```mermaid
flowchart TD
    A["email:password -> hamid@test.ma:Password123!"] --> B["Encodage Base64 -> aGFtaWRAdGVzdC5tYTpQYXNzd29yZDEyMyE="]
    B --> C["Header HTTP -> Authorization: Basic aGFtaWRAdGVzdC5tYTpQYXNzd29yZDEyMyE="]
    C --> D["BasicAuthenticationFilter décode et authentifie"]
    D -->|Valide| E["SecurityContextHolder rempli -> 200 OK"]
    D -->|Invalide ou absent| F["401 Unauthorized"]
```

---

## E - CSRF, CORS, Sessions et Form Login (documentation)

### 1. CSRF (Cross-Site Request Forgery)
- **Fonctionnement** : Dans une application classique avec cookies de session, un jeton CSRF secret est généré par le serveur et vérifié sur chaque requête modificatrice (`POST`, `PUT`, `DELETE`).
- **Pourquoi désactivé dans notre API REST stateless** : Le navigateur n'envoie pas automatiquement un header `Authorization: Basic` depuis un site tiers comme il le fait avec un cookie `JSESSIONID`. Sans cookie d'authentification, le risque CSRF n'existe pas.

### 2. CORS (Cross-Origin Resource Sharing)
- **Same-Origin Policy** : Par défaut, un navigateur bloque les appels AJAX d'un domaine `http://localhost:4200` vers `http://localhost:8080`.
- **CORS** : Permet au backend de déclarer les origines, méthodes (`GET`, `POST`, `PUT`, `DELETE`) et headers (`Authorization`, `Content-Type`) autorisés.
- **Requête Preflight `OPTIONS`** : Avant d'envoyer une requête avec `Authorization` ou `Content-Type: application/json`, le navigateur envoie une requête `OPTIONS` pour vérifier les permissions CORS du serveur.

### 3. Sessions (`JSESSIONID`)
- En mode stateful, le serveur crée une session identifiée par un cookie `JSESSIONID`.
- **Session Fixation** : Protection par régénération de l'ID de session à la connexion.
- **Remember-Me** : Cookie persistant permettant de rester connecté après fermeture du navigateur.
- **Logout** : Invalidation de la session serveur et suppression du cookie.

### 4. `formLogin()` vs Basic Auth
| Critère | Form Login (`formLogin()`) | Basic Auth (`httpBasic()`) |
|---|---|---|
| **Mode** | **Stateful** (session HTTP `JSESSIONID`) | **Stateless** (aucune session) |
| **Filtre principal** | `UsernamePasswordAuthenticationFilter` | `BasicAuthenticationFilter` |
| **Stockage SecurityContext** | Persisté en `HttpSession` | Recréé à chaque requête en `ThreadLocal` |
| **Réponse si non authentifié** | Redirection `302` vers `/login` (`loginSuccess` / `loginFailure`) | Code HTTP `401 Unauthorized` |
| **Usage typique** | Applications Web MVC / Thymeleaf | APIs REST / POC / clients programmatiques |

### Schéma Form Login (stateful)

```mermaid
flowchart LR
    U["Navigateur (POST /login)"] --> UPF["UsernamePasswordAuthenticationFilter"]
    UPF --> AM["AuthenticationManager"]
    AM --> DAP["DaoAuthenticationProvider"]
    DAP -->|Succès| SC["SecurityContext stocké dans HttpSession (JSESSIONID)"]
    SC --> Redir["Redirection loginSuccess"]
    DAP -->|Échec| Fail["Redirection loginFailure (/login?error)"]
```
