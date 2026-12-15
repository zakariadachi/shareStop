#!/bin/bash
# =============================================================================
# Script de commit complet du projet Covoiturage
# Usage : bash commits.sh
# =============================================================================

BASE="src/main/java/ma/youcode/covoiturage"
RES="src/main/resources"
TEST="src/test/java/ma/youcode/covoiturage"

# 1
git add pom.xml
git commit -m "Ajouter les dépendances de base du projet Spring Boot"

# 2
git add docker-compose.yml
git commit -m "Ajouter la configuration Docker PostgreSQL"

# 3
git add $RES/db/changelog/db.changelog-master.yaml
git commit -m "Configurer le changelog principal Liquibase"

# 4
git add $RES/db/changelog/001-create-conducteur.yaml
git commit -m "Créer la migration SQL de la table conducteurs"

# 5
git add $BASE/entity/Conducteur.java
git commit -m "Ajouter l'entité Conducteur"

# 6
git add $BASE/repository/ConducteurRepository.java
git commit -m "Ajouter le repository Conducteur"

# 7
git add $BASE/CovoiturageApplication.java
git commit -m "Initialiser l'application Spring Boot"

# 8
git add .gitattributes .gitignore
git commit -m "Ajouter les règles d'exclusion Git et la configuration des attributs"

# 9
git add $BASE/dto/ConducteurRequestDTO.java
git commit -m "Ajouter le DTO de création Conducteur avec validations"

# 10
git add $BASE/dto/ConducteurResponseDTO.java
git commit -m "Ajouter le DTO de réponse Conducteur"

# 11
git add pom.xml
git commit -m "Configurer le processeur MapStruct"

# 12
git add $BASE/mapper/ConducteurMapper.java
git commit -m "Ajouter le mapper Conducteur"

# 13
git add $BASE/service/ConducteurService.java
git commit -m "Ajouter l'interface ConducteurService"

# 14
git add $BASE/service/impl/ConducteurServiceImpl.java
git commit -m "Implémenter ConducteurService : création et recherche par id"

# 15
git add $BASE/mapper/ConducteurMapper.java
git commit -m "Ignorer l'identifiant lors du mapping du conducteur"

# 16
git add $BASE/controller/ConducteurController.java
git commit -m "Ajouter le controller Conducteur : création et recherche par id"

# 17
git add $BASE/exception/ResourceNotFoundException.java $BASE/exception/GlobalExceptionHandler.java
git commit -m "Gérer les conducteurs introuvables avec une réponse 404"

# 18
git add $BASE/exception/ResourceNotFoundException.java
git commit -m "Ajouter ResourceNotFoundException"

# 19
git add $BASE/exception/ErrorResponse.java
git commit -m "Ajouter ErrorResponse pour uniformiser les réponses d'erreur"

# 20
git add $BASE/exception/GlobalExceptionHandler.java
git commit -m "Utiliser ErrorResponse dans le gestionnaire d'exceptions global"

# 21
git add $BASE/exception/BusinessRuleException.java $BASE/exception/ForbiddenException.java $BASE/exception/GlobalExceptionHandler.java
git commit -m "Ajouter la gestion des exceptions BusinessRule et Forbidden dans GlobalExceptionHandler"

# 22
git add $BASE/entity/Conducteur.java $BASE/entity/Vehicule.java
git commit -m "Ajouter la relation entre Vehicule et Conducteur dans l'entité Conducteur"

# 23
git add $BASE/controller/ConducteurController.java
git commit -m "Ajouter les endpoints lister, modifier et supprimer dans ConducteurController"

# 24
git add $BASE/service/impl/ConducteurServiceImpl.java $BASE/service/ConducteurService.java
git commit -m "Implémenter findAll, modifier et supprimer dans ConducteurServiceImpl"

# 25
git add $BASE/mapper/ConducteurMapper.java
git commit -m "Ajouter la méthode updateEntity dans ConducteurMapper"

# 26
git add $BASE/entity/Vehicule.java
git commit -m "Ajouter l'entité Vehicule"

# 27
git add $BASE/entity/Passager.java
git commit -m "Ajouter l'entité Passager"

# 28
git add $BASE/entity/Trajet.java $BASE/entity/StatutTrajet.java
git commit -m "Ajouter l'entité Trajet et l'enum StatutTrajet"

# 29
git add $BASE/entity/PointArret.java
git commit -m "Ajouter l'entité PointArret"

# 30
git add $BASE/entity/Reservation.java $BASE/entity/StatutReservation.java
git commit -m "Ajouter l'entité Reservation et l'enum StatutReservation"

# 31
git add $RES/db/changelog/
git commit -m "Ajouter les changelogs de création des tables dans le master Liquibase"

# 32
git add $BASE/dto/VehiculeRequestDTO.java $BASE/dto/VehiculeResponseDTO.java
git commit -m "Ajouter les DTOs Vehicule"

# 33
git add $BASE/dto/PassagerRequestDTO.java $BASE/dto/PassagerResponseDTO.java
git commit -m "Ajouter les DTOs Passager"

# 34
git add $BASE/dto/TrajetRequestDTO.java $BASE/dto/TrajetResponseDTO.java $BASE/dto/TrajetSearchRequestDTO.java
git commit -m "Ajouter les DTOs Trajet"

# 35
git add $BASE/dto/PointArretRequestDTO.java $BASE/dto/PointArretResponseDTO.java
git commit -m "Ajouter les DTOs PointArret"

# 36
git add $BASE/dto/ReservationRequestDTO.java $BASE/dto/ReservationResponseDTO.java
git commit -m "Ajouter les DTOs Reservation"

# 37
git add $BASE/mapper/VehiculeMapper.java
git commit -m "Ajouter le mapper Vehicule"

# 38
git add $BASE/mapper/PassagerMapper.java
git commit -m "Ajouter le mapper Passager"

# 39
git add $BASE/mapper/TrajetMapper.java
git commit -m "Ajouter le mapper Trajet"

# 40
git add $BASE/mapper/PointArretMapper.java
git commit -m "Ajouter le mapper PointArret"

# 41
git add $BASE/mapper/ReservationMapper.java
git commit -m "Ajouter le mapper Reservation"

# 42
git add $BASE/repository/VehiculeRepository.java
git commit -m "Ajouter le repository Vehicule"

# 43
git add $BASE/repository/PassagerRepository.java
git commit -m "Ajouter le repository Passager"

# 44
git add $BASE/repository/TrajetRepository.java
git commit -m "Ajouter le repository Trajet"

# 45
git add $BASE/repository/PointArretRepository.java
git commit -m "Ajouter le repository PointArret"

# 46
git add $BASE/repository/ReservationRepository.java
git commit -m "Ajouter le repository Reservation"

# 47
git add $BASE/service/VehiculeService.java
git commit -m "Ajouter l'interface VehiculeService"

# 48
git add $BASE/service/PassagerService.java
git commit -m "Ajouter l'interface PassagerService"

# 49
git add $BASE/service/TrajetService.java
git commit -m "Ajouter l'interface TrajetService"

# 50
git add $BASE/service/ReservationService.java
git commit -m "Ajouter l'interface ReservationService"

# 51
git add $BASE/service/impl/VehiculeServiceImpl.java
git commit -m "Implémenter VehiculeServiceImpl avec vérification du conducteur propriétaire"

# 52
git add $BASE/service/impl/PassagerServiceImpl.java
git commit -m "Implémenter PassagerServiceImpl avec recherche par email"

# 53
git add $BASE/service/impl/TrajetServiceImpl.java
git commit -m "Implémenter TrajetServiceImpl avec validation des points d'arrêt et contrôle du propriétaire"

# 54
git add $BASE/service/impl/ReservationServiceImpl.java
git commit -m "Implémenter ReservationServiceImpl avec validation des places et annulation sous 24h"

# 55
git add $BASE/controller/VehiculeController.java
git commit -m "Ajouter le controller Vehicule"

# 56
git add $BASE/controller/PassagerController.java
git commit -m "Ajouter le controller Passager"

# 57
git add $BASE/controller/TrajetController.java
git commit -m "Ajouter le controller Trajet"

# 58
git add $BASE/exception/ForbiddenException.java
git commit -m "Ajouter ForbiddenException pour les accès non autorisés"

# 59
git add $BASE/exception/BusinessRuleException.java
git commit -m "Ajouter BusinessRuleException pour les règles métier"

# 60
git add $RES/db/changelog/002-create-vehicule.yaml
git commit -m "Ajouter le changelog de création de la table vehicule"

# 61
git add $RES/db/changelog/003-create-passager.yaml
git commit -m "Ajouter le changelog de création de la table passager"

# 62
git add $RES/db/changelog/004-create-trajet.yaml
git commit -m "Ajouter le changelog de création de la table trajet"

# 63
git add $RES/db/changelog/005-create-point-arret.yaml
git commit -m "Ajouter le changelog de création de la table point_arret"

# 64
git add $RES/db/changelog/006-create-reservation.yaml
git commit -m "Ajouter le changelog de création de la table reservation"

# 65
git add $BASE/dto/TrajetSearchProjection.java
git commit -m "Ajouter la projection de recherche de trajets"

# 66
git add $BASE/repository/TrajetRepository.java
git commit -m "Ajouter la requête de recherche de trajets dans TrajetRepository"

# 67
git add $BASE/service/TrajetService.java $BASE/service/impl/TrajetServiceImpl.java
git commit -m "Ajouter les méthodes de calcul dans TrajetService"

# 68
git add $BASE/repository/ReservationRepository.java
git commit -m "Ajouter les méthodes de réservation dans ReservationRepository"

# 69
git add $BASE/repository/VehiculeRepository.java
git commit -m "Mettre à jour VehiculeRepository"

# 70
git add $BASE/dto/
git commit -m "Documenter les DTOs avec annotations OpenAPI"

# 71
git add $BASE/controller/
git commit -m "Documenter les controllers avec annotations OpenAPI"

# 72
git add pom.xml $BASE/config/OpenApiConfig.java
git commit -m "Ajouter la configuration Swagger et la dépendance SpringDoc OpenAPI"

# 73
git add $TEST/service/impl/TrajetServiceImplTest.java $TEST/service/impl/ReservationServiceImplTest.java
git commit -m "Ajouter les tests unitaires Trajet et Reservation"

# 74
git add README.md
git commit -m "Ajouter la documentation README initiale"

# 75
git add docs/
git commit -m "Ajouter la documentation théorique Spring Security"

# 76
git add pom.xml
git commit -m "Ajouter la dépendance Spring Security"

# 77
git add $BASE/entity/Role.java $BASE/entity/Utilisateur.java
git commit -m "Ajouter l'enum Role et l'entité Utilisateur"

# 78
git add $BASE/security/SecurityConfig.java
git commit -m "Configurer Spring Security Basic Auth stateless avec BCryptPasswordEncoder"

# 79
git add $BASE/entity/Conducteur.java $BASE/entity/Passager.java
git commit -m "Lier les entités Conducteur et Passager à Utilisateur"

# 80
git add $RES/db/changelog/007-create-utilisateur.yaml $RES/db/changelog/db.changelog-master.yaml
git commit -m "Ajouter la migration SQL de la table utilisateurs"

# 81
git add $BASE/repository/UtilisateurRepository.java
git commit -m "Ajouter UtilisateurRepository"

# 82
git add $BASE/repository/ConducteurRepository.java $BASE/repository/PassagerRepository.java
git commit -m "Adapter la recherche Conducteur et Passager sur l'entité Utilisateur"

# 83
git add $BASE/dto/ConducteurRegisterRequestDTO.java $BASE/dto/PassagerRegisterRequestDTO.java
git commit -m "Ajouter les DTOs d'inscription Conducteur et Passager"

# 84
git add $BASE/dto/ConducteurRequestDTO.java $BASE/dto/PassagerRequestDTO.java
git commit -m "Mettre à jour les DTOs de requête Conducteur et Passager"

# 85
git add $BASE/mapper/ConducteurMapper.java $BASE/mapper/PassagerMapper.java
git commit -m "Ignorer le champ utilisateur dans les mappers Conducteur et Passager"

# 86
git add $BASE/security/CustomUserDetailsService.java
git commit -m "Ajouter CustomUserDetailsService"

# 87
git add $BASE/service/AuthService.java
git commit -m "Ajouter l'interface AuthService"

# 88
git add $BASE/service/impl/AuthServiceImpl.java
git commit -m "Implémenter AuthService : inscription conducteur et passager"

# 89
git add $BASE/controller/AuthController.java
git commit -m "Ajouter AuthController avec les endpoints d'inscription"

# 90
git add $BASE/service/ $BASE/controller/
git commit -m "Mettre à jour les services et controllers pour la sécurité"

# 91
git add $TEST/../../../resources/application.yaml
git commit -m "Ajouter la configuration de test avec base H2"

# 92
git add $TEST/security/AuthSecurityIntegrationTest.java
git commit -m "Ajouter les tests d'intégration Spring Security"

# 93
git add $TEST/service/impl/AuthServiceImplTest.java
git commit -m "Ajouter les tests unitaires AuthService"

# 94
git add Covoiturage_JWT_Security.postman_collection.json Covoiturage_API_Local.postman_environment.json
git commit -m "Ajouter la collection Postman pour les tests de sécurité"

# 95
git add README.md
git commit -m "Mettre à jour le README avec la section sécurité"

# --- MSTOP-51 : Remplacement Basic Auth par JWT stateless ---

# 96
git add pom.xml
git commit -m "MSTOP-51 : Ajouter les dépendances JJWT"

# 97
git add $RES/application.yaml
git commit -m "MSTOP-51 : Configurer le secret et l'expiration JWT dans application.yaml"

# 98
git add $BASE/security/JwtService.java
git commit -m "MSTOP-51 : Implémenter JwtService pour la génération et la validation des tokens"

# 99
git add $BASE/security/JwtAuthenticationFilter.java
git commit -m "MSTOP-51 : Implémenter JwtAuthenticationFilter pour l'extraction du token Bearer"

# 100
git add $BASE/security/SecurityConfig.java
git commit -m "MSTOP-51 : Remplacer Basic Auth par la sécurité stateless JWT dans SecurityConfig"

# 101
git add $BASE/dto/LoginRequestDTO.java
git commit -m "Ajouter le DTO LoginRequest"

# 102
git add $BASE/dto/LoginResponseDTO.java
git commit -m "Ajouter le DTO LoginResponse"

# 103
git add $BASE/service/impl/AuthServiceImpl.java $BASE/service/AuthService.java
git commit -m "Implémenter l'authentification JWT dans AuthService"

# 104
git add $BASE/controller/AuthController.java
git commit -m "Exposer l'endpoint de login JWT dans AuthController"

# 105
git add $BASE/entity/RefreshToken.java
git commit -m "Ajouter l'entité RefreshToken"

# 106
git add $RES/db/changelog/008-create-refresh-token.yaml $RES/db/changelog/db.changelog-master.yaml
git commit -m "Ajouter la migration SQL de la table refresh_tokens"

# 107
git add $BASE/repository/RefreshTokenRepository.java
git commit -m "Ajouter RefreshTokenRepository"

# --- MSTOP-58 : Uniformisation des réponses 401 et 403 ---

# 108
git add $BASE/security/SecurityErrorHandler.java $BASE/security/SecurityConfig.java $RES/application.yaml
git commit -m "MSTOP-58 : Uniformiser les réponses 401 et 403 avec SecurityErrorHandler"
