# Plateforme de Covoiturage Multi-Étapes

Application backend développée avec **Java 17** et **Spring Boot 4**, permettant la gestion complète d'une plateforme de covoiturage multi-étapes avec calcul d'itinéraires intermédiaires, tarification proportionnelle, recherche avancée et gestion du cycle de vie des réservations.

---

## 🚀 Technologies utilisées

- **Langage & Framework** : Java 17, Spring Boot 4.1.2
- **Accès aux données** : Spring Data JPA, Hibernate ORM
- **Base de données** : PostgreSQL (Production), H2 Database (Tests)
- **Gestion des migrations** : Liquibase
- **Mapping & Modèles** : MapStruct 1.6.3, DTOs sous forme de Java Records, Lombok
- **Validation** : Jakarta Bean Validation (Hibernate Validator)
- **Documentation API** : SpringDoc OpenAPI 3.1.1 (Swagger UI)
- **Tests** : JUnit 5, Mockito, AssertJ, Postman

---

## 📋 Fonctionnalités principales

### 1. Conducteurs & Véhicules
- Enregistrement, consultation, mise à jour et recherche de conducteurs.
- Gestion des véhicules avec validation de la capacité (entre 1 et 8 places).
- Règle d'intégrité : un conducteur ne peut publier qu'avec ses propres véhicules.
- Protection contre la suppression d'un véhicule rattaché à un trajet existant.

### 2. Trajets multi-étapes
- Publication de trajets composés d'au moins deux points d'arrêt ordonnés chronologiquement.
- Règle tarifaire : le premier point d'arrêt a un prix de 0 DH, les étapes suivantes ont des prix cumulés strictement croissants.
- Calcul dynamique en temps réel des places restantes (`placesProposees - placesReservees`).
- Détermination automatique des villes extrêmes et de l'heure de départ.

### 3. Recherche multicritère paginée
- Recherche par ville de départ, ville d'arrivée et date.
- Prise en charge des segments intermédiaires (ex: Casablanca → Settat → Marrakech permet la recherche Settat → Marrakech).
- Respect de l'ordre séquentiel des étapes (rejet des trajets en sens inverse).
- Calcul dynamique du prix du tronçon (`prixArrivee - prixDepart`).
- Filtrage optionnel par budget maximal (`prixMax`) et disponibilité des places.

### 4. Réservations & Annulation en cascade
- Réservation de places entre deux points d'arrêt d'un même trajet avec calcul automatique du montant.
- Passage automatique du statut du trajet à `COMPLET` lorsque la capacité est atteinte.
- Annulation par le passager autorisée jusqu'à 24 heures avant le départ (remise en disponibilité des places et retour au statut `PUBLIE` si le trajet était complet).
- Annulation d'un trajet par son conducteur avec annulation automatique en cascade de toutes les réservations confirmées.

---

## 🛠️ Installation et Démarrage

### Prérequis
- Java JDK 17 ou supérieur
- Maven 3.8+ (ou utiliser le wrapper `./mvnw`)
- PostgreSQL démarré avec une base de données configurée

### Configuration (`src/main/resources/application.yaml`)
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/covoiturage_db
    username: postgres
    password: your_password
  jpa:
    hibernate:
      ddl-auto: validate
  liquibase:
    change-log: classpath:db/changelog/db.changelog-master.yaml
```

### Lancement de l'application
```bash
./mvnw clean spring-boot:run
```

L'application démarre par défaut sur le port `8080`.

---

## 📖 Documentation de l'API (Swagger UI)

Une fois l'application lancée, la documentation interactive est consultable aux adresses :
- **Swagger UI** : [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- **Spécification OpenAPI JSON** : [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

---

## 🧪 Tests

### Tests unitaires et d'intégration (Maven)
Pour exécuter la suite de tests automatisés :
```bash
./mvnw clean test
```

### Tests Postman
La suite complète de tests fonctionnels et les 11 scénarios officiels sont disponibles dans les fichiers :
- `Covoiturage_API_Complete_Tests.postman_collection.json` (98 tests automatisés)
- `Covoiturage_API_Local.postman_environment.json`
- Voir le guide détaillé dans [README_POSTMAN.md](README_POSTMAN.md).
