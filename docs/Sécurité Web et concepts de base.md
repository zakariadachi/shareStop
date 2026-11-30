***A. Sécurité Web et concepts de base***

      1- Authentification
            c'est le mécanisme qui permet de verifier l'identité d'un utilisateur.
            Exemple dans notre plateforme :
                - Le conducteur saisit son email et son mot de passe.
                - Spring Security vérifie ses identifiants.
    
    2- Autorisation:
        c'est le mécanisme qui verifié si un utilisateur a le droit d'effectuer une action.4. Session Fixation
    
        Exemple :
            - Un conducteur authentifié peut gérer ses propres trajets.
            - Un passager authentifié peut réserver un trajet.

***A.2 — Les attaques Web courantes***

    1. Brute Force (force brute)
        Un attaquant essaie plusieurs mot de passe jusqu'à trouver le bon.

    2. XSS (Cross-Site Scripting)
        Un attaquant injecte du code JavaScript malveillant dans une page web pour l'exécuter chez les autres utilisateurs.

        Exemple : injecter un script dans le nom d'un utilisateur.

    3. CSRF (Cross-Site Request Forgery)
        Un attaquant pousse un utilisateur déjà connecté à effectuer une action sans son accord.

        Exemple : déclencher une demande d'annulation d'une réservation à son insu.

      4. Session Fixation
        Un attaquant force une victime à utiliser un identifiant de session qu'il connaît déjà.
        
        Exemple : après connexion, la victime continue d'utiliser le même identifiant de session connu par l'attaquant.

      5. Vol de session (Session Hijacking)
        Un attaquant récupère l'identifiant de session d'un utilisateur pour accéder à son compte.

        Exemple : voler le cookie JSESSIONID d'un conducteur.
