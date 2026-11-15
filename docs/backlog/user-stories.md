# SkillGap

## Backlog produit initial et user stories

Version 1.0 du backlog, proposition pour validation collective.

## Légende des priorités

- P0 : indispensable au MVP.
- P1 : important, à intégrer après les fonctionnalités indispensables.
- P2 : extension facultative.

Les priorités restent à valider collectivement avant le premier sprint.

# EPIC 1. Comptes et authentification

## US-01. Créer un compte

En tant que visiteur, je veux créer un compte afin d'accéder aux fonctionnalités de SkillGap.

Priorité : P0.

Critères d'acceptation :

- L'utilisateur renseigne les informations obligatoires du formulaire d'inscription.
- Le système ne crée pas de second compte pour une adresse e-mail déjà associée à un compte.
- La réponse à une demande valide ne révèle pas si l'adresse e-mail est déjà associée à un compte.
- Le mot de passe est stocké sous forme hachée, jamais en clair.
- Le compte est créé lorsque toutes les validations réussissent.
- Le système affiche un message compréhensible en cas d'erreur et une confirmation neutre après une demande valide.

Coordination : Backend et Frontend.

Dépendances :
- Prérequis : Aucun (Point d'entrée utilisateur).
- Bloque : US-02 (Se connecter et gérer son profil).

## US-02. Se connecter et gérer son profil

En tant qu'utilisateur, je veux me connecter et consulter mon profil afin d'accéder à mes informations et à mes fonctionnalités autorisées.

Priorité : P0.

Critères d'acceptation :

- L'utilisateur accède à son compte avec des identifiants valides.
- Le système refuse une authentification invalide.
- L'utilisateur peut se déconnecter.
- Les ressources protégées sont accessibles uniquement aux utilisateurs autorisés.
- Un utilisateur ne consulte ni ne modifie les informations privées d'un autre utilisateur.

Coordination : Backend, avec contribution du Frontend et du responsable QA.

Dépendances :
- Prérequis : US-01 (Créer un compte).
- Bloque : US-03 (Choisir un métier cible), US-15 (Administrer les utilisateurs et les accès).

# EPIC 2. Métiers et référentiel de compétences

## US-03. Choisir un métier cible

En tant qu'apprenant, je veux choisir un métier cible afin d'identifier les compétences nécessaires pour exercer ce métier.

Priorité : P0.

Critères d'acceptation :

- Le système présente les métiers disponibles.
- L'apprenant sélectionne un métier actif.
- Le système affiche les compétences associées au métier.
- Chaque compétence possède un niveau attendu défini dans le référentiel.
- Le choix du métier est enregistré dans le profil ou dans le contexte de l'évaluation.

Coordination : Backend et Frontend.

Dépendances :
- Prérequis : US-02 (Se connecter), US-04 (Gérer les métiers et les compétences).
- Bloque : US-06 (Passer un QCM).

## US-04. Gérer les métiers et les compétences

En tant qu'administrateur, je veux gérer le référentiel des métiers et des compétences afin de maintenir les exigences professionnelles à jour.

Priorité : P0.

Critères d'acceptation :

- Un administrateur autorisé crée, consulte, modifie et désactive un métier.
- Un administrateur associe des compétences à un métier.
- Chaque association contient un niveau attendu.
- Le système refuse les associations invalides ou les données obligatoires manquantes.
- Un utilisateur non autorisé ne modifie pas le référentiel.

Coordination : Backend et Base de données.

Dépendances :
- Prérequis : Aucun (Peut être amorcé via migration/seeding initial).
- Bloque : US-03 (Choisir un métier cible), US-05 (Gérer la banque de questions), US-14 (Gérer les ressources d'apprentissage).

# EPIC 3. Évaluations par QCM

## US-05. Gérer la banque de questions

En tant qu'administrateur, je veux créer et organiser les questions du QCM afin de proposer des évaluations pertinentes pour les métiers ciblés.

Priorité : P0.

Critères d'acceptation :

- L'administrateur crée et modifie une question.
- Chaque question possède des choix de réponse et une correction définie.
- Chaque question est associée à au moins une compétence.
- Le niveau de difficulté est enregistré.
- Le système valide les données avant leur publication.

Coordination : Backend et Base de données.

Dépendances :
- Prérequis : US-04 (Gérer les métiers et les compétences).
- Bloque : US-06 (Passer un QCM).

## US-06. Passer un QCM

En tant qu'apprenant, je veux répondre aux questions d'une évaluation afin de mesurer mes connaissances.

Priorité : P0.

Critères d'acceptation :

- L'apprenant démarre une évaluation associée à un métier cible.
- Le système présente les questions et les choix de réponse.
- L'apprenant soumet ses réponses.
- Le système refuse les soumissions invalides.
- Les réponses et l'état de l'évaluation sont enregistrés.
- L'apprenant reçoit une confirmation lorsque la soumission réussit.

Coordination : Backend et Frontend.

Dépendances :
- Prérequis : US-03 (Choisir un métier cible), US-05 (Gérer la banque de questions).
- Bloque : US-07 (Consulter les résultats et les lacunes).

## US-07. Consulter les résultats et les lacunes

En tant qu'apprenant, je veux consulter mes résultats par compétence afin d'identifier les compétences à améliorer.

Priorité : P0.

Critères d'acceptation :

- Le système calcule le score global selon le barème défini.
- Le système calcule un résultat pour chaque compétence évaluée.
- Le système compare le niveau observé au niveau attendu pour le métier cible.
- Le rapport distingue les compétences maîtrisées des compétences à améliorer selon les seuils configurés.
- Les résultats sont enregistrés et restent consultables par l'apprenant concerné.

Coordination : Backend, Frontend et QA.

Dépendances :
- Prérequis : US-06 (Passer un QCM).
- Bloque : US-08 (Recevoir des recommandations personnalisées), US-12 (Consulter l'historique et réévaluer ses compétences).

# EPIC 4. Recommandations et parcours d'apprentissage

## US-08. Recevoir des recommandations personnalisées

En tant qu'apprenant, je veux recevoir des ressources d'apprentissage adaptées à mes lacunes afin de savoir quoi apprendre en priorité.

Priorité : P0.

Critères d'acceptation :

- Le système transmet au moteur de recommandation le métier cible et les résultats par compétence.
- Le moteur retourne une liste de ressources classées par pertinence.
- Chaque recommandation identifie la compétence visée.
- Chaque recommandation présente une justification compréhensible.
- La version du modèle utilisée est traçable lorsque le modèle ML intervient.
- Les ressources retournées existent dans le catalogue et correspondent aux critères de recherche.

Coordination : ML/MLOps et Backend.

Dépendances :
- Prérequis : US-07 (Consulter les résultats et les lacunes), US-17 (Valider un nouveau modèle avant sa mise en service).
- Bloque : US-09 (Maintenir les recommandations en cas d'échec ML), US-10 (Consulter un parcours d'apprentissage).

## US-09. Maintenir les recommandations lorsque le service ML échoue

En tant qu'apprenant, je veux recevoir des recommandations alternatives lorsque le service ML est indisponible afin de poursuivre mon parcours.

Priorité : P0.

Critères d'acceptation :

- Le backend détecte un délai d'attente dépassé ou une erreur du service ML.
- Le système applique un mécanisme de repli fondé sur des règles métier.
- Les ressources alternatives respectent les compétences à améliorer et les prérequis.
- L'utilisateur reçoit une réponse exploitable plutôt qu'une erreur technique non maîtrisée.
- L'incident du service ML est journalisé sans exposer de données sensibles.

Coordination : Backend, ML/MLOps et DevOps.

Dépendances :
- Prérequis : US-08 (Recevoir des recommandations personnalisées).
- Bloque : Aucun (Mécanisme de résilience/sécurité opérationnelle).

## US-10. Consulter un parcours d'apprentissage

En tant qu'apprenant, je veux obtenir un parcours d'apprentissage ordonné afin de progresser étape par étape vers mon objectif professionnel.

Priorité : P0.

Critères d'acceptation :

- Le parcours est lié au métier cible et aux résultats de l'évaluation.
- Les compétences prioritaires sont identifiées.
- Les étapes respectent les prérequis définis.
- Chaque étape présente ses ressources et son objectif d'apprentissage.
- Le parcours est enregistré et consultable ultérieurement.

Coordination : Backend, Frontend et ML/MLOps.

Dépendances :
- Prérequis : US-08 (Recevoir des recommandations personnalisées), US-14 (Gérer les ressources d'apprentissage).
- Bloque : US-11 (Suivre la progression).

# EPIC 5. Suivi et tableaux de bord

## US-11. Suivre la progression

En tant qu'apprenant, je veux marquer les ressources terminées afin de suivre mon avancement dans mon parcours.

Priorité : P0.

Critères d'acceptation :

- L'apprenant marque une ressource comme commencée ou terminée selon les états retenus par l'équipe.
- La progression est persistée en base de données.
- La progression reste cohérente après une nouvelle connexion.
- Le système calcule l'avancement du parcours selon une règle définie.
- L'apprenant peut consulter les étapes restantes.

Coordination : Backend et Frontend.

Dépendances :
- Prérequis : US-10 (Consulter un parcours d'apprentissage).
- Bloque : US-13 (Consulter le tableau de bord).

## US-12. Consulter l'historique et réévaluer ses compétences

En tant qu'apprenant, je veux conserver l'historique de mes évaluations afin de comparer mes résultats dans le temps.

Priorité : P1.

Critères d'acceptation :

- Chaque nouvelle évaluation est conservée séparément.
- L'apprenant consulte ses évaluations précédentes.
- Le système compare les résultats par compétence entre deux évaluations.
- Le système indique les évolutions positives, les stagnations et les lacunes persistantes.
- Les évaluations précédentes ne sont pas écrasées par les nouvelles.

Coordination : Backend, Frontend et QA.

Dépendances :
- Prérequis : US-07 (Consulter les résultats et les lacunes).
- Bloque : US-13 (Consulter le tableau de bord).

## US-13. Consulter le tableau de bord

En tant qu'apprenant, je veux visualiser mes compétences, mes recommandations et ma progression afin de comprendre l'état de mon apprentissage.

Priorité : P1.

Critères d'acceptation :

- Le tableau de bord affiche le métier cible.
- Il présente les scores et les compétences prioritaires.
- Il présente les recommandations et l'état du parcours.
- Il affiche la progression à partir des données enregistrées.
- Un état vide est présenté lorsque l'apprenant n'a pas encore effectué d'évaluation.

Coordination : Frontend et Backend.

Dépendances :
- Prérequis : US-11 (Suivre la progression), US-12 (Consulter l'historique).
- Bloque : Aucun (Tableau de bord de synthèse).

# EPIC 6. Administration fonctionnelle

## US-14. Gérer les ressources d'apprentissage

En tant qu'administrateur, je veux gérer le catalogue de ressources afin de proposer des supports pertinents et accessibles.

Priorité : P1.

Critères d'acceptation :

- L'administrateur ajoute et modifie les métadonnées d'une ressource.
- Une ressource possède un titre, un type, un niveau, un lien et une ou plusieurs compétences ciblées.
- Le système valide les champs obligatoires et le format du lien.
- Une ressource indisponible est désactivée ou signalée.
- Les utilisateurs ordinaires ne modifient pas le catalogue.

Coordination : Backend, Frontend et Base de données.

Dépendances :
- Prérequis : US-04 (Gérer les métiers et les compétences).
- Bloque : US-10 (Consulter un parcours d'apprentissage).

## US-15. Administrer les utilisateurs et les accès

En tant qu'administrateur autorisé, je veux gérer les comptes et les rôles afin de protéger les fonctionnalités réservées.

Priorité : P1.

Critères d'acceptation :

- L'administrateur consulte les comptes autorisés par son rôle.
- Il attribue uniquement les rôles fixes `LEARNER` et `ADMIN`; la création de rôles et les matrices de permissions sont hors périmètre.
- Les changements de rôles sont contrôlés côté serveur et protégés contre les mises à jour concurrentes.
- Chaque changement effectif est enregistré de manière atomique avec les identifiants et instantanés d'identité de l'administrateur et de la cible, les anciens et nouveaux rôles et l'horodatage.
- Les jetons émis avant un changement effectif sont invalidés immédiatement.
- L'utilisateur concerné est redirigé vers la connexion avec un message expliquant que ses permissions ont changé.
- Aucun utilisateur ne peut s'attribuer lui-même des privilèges administratifs.

Coordination : Backend, sécurité et QA.

Dépendances :
- Prérequis : US-02 (Se connecter et gérer son profil).
- Bloque : Aucun (Administration des privilèges système).

# EPIC 7. ML et MLOps

## US-16. Tracer les expériences et les modèles

En tant que responsable ML, je veux enregistrer les expériences et les versions des modèles afin de comparer et reproduire les entraînements.

Priorité : P0 pour le socle MLOps.

Critères d'acceptation :

- Chaque entraînement enregistre les paramètres utilisés.
- Les métriques d'évaluation sont associées à l'expérience.
- Les artefacts du modèle sont enregistrés.
- Chaque modèle retenu possède une version identifiable.
- Les informations nécessaires à la reproduction d'une expérience sont documentées.

Coordination : ML/MLOps.

Dépendances :
- Prérequis : Aucun (Démarrage autonome du pipeline MLOps).
- Bloque : US-17 (Valider un nouveau modèle avant sa mise en service).

## US-17. Valider un nouveau modèle avant sa mise en service

En tant que responsable ML, je veux comparer un nouveau modèle à une baseline et au modèle en service afin d'éviter la promotion d'un modèle insuffisamment performant.

Priorité : P0 pour le socle MLOps.

Critères d'acceptation :

- Les données d'entraînement et de test sont séparées selon une stratégie définie.
- Le modèle est évalué avec des métriques adaptées à la tâche.
- Les résultats sont comparés à ceux de la baseline et du modèle actuel.
- Les seuils d'acceptation sont définis avant l'évaluation.
- Un modèle qui ne respecte pas les critères est rejeté.
- Le modèle existant reste disponible après le rejet d'un candidat.
- Le modèle approuvé est versionné avant son déploiement.

Coordination : ML/MLOps et QA.

Dépendances :
- Prérequis : US-16 (Tracer les expériences et les modèles).
- Bloque : US-08 (Recevoir des recommandations personnalisées).

## US-18. Fournir un service de prédiction

En tant que développeur du backend, je veux appeler une API ML documentée afin d'obtenir des recommandations classées à partir des résultats d'une évaluation.

Priorité : P0.

Critères d'acceptation :

- L'API accepte un contrat de requête documenté.
- Elle valide les données entrantes.
- Elle retourne les ressources classées, les scores et les justifications disponibles.
- Elle identifie la version du modèle utilisé.
- Elle retourne des erreurs maîtrisées lorsque la requête est invalide ou que le modèle n'est pas disponible.
- Des tests automatisés valident les cas normaux et les cas d'erreur.

Coordination : ML/MLOps et Backend.

# EPIC 8. DevOps, déploiement et supervision

## US-19. Automatiser les tests et les contrôles de qualité

En tant que membre de l'équipe de développement, je veux exécuter automatiquement les tests et les contrôles lors d'une Pull Request afin de détecter les régressions avant la fusion.

Priorité : P0.

Critères d'acceptation :

- Une Pull Request déclenche le pipeline CI.
- Les tests du frontend, du backend et du service ML sont exécutés.
- Les échecs empêchent la validation automatique de la Pull Request selon les règles du dépôt.
- Les contrôles configurés de qualité et de dépendances sont exécutés.
- Les résultats sont consultables par l'équipe.

Coordination : DevOps/QA, avec contribution de tous les développeurs.

## US-20. Construire et versionner les images Docker

En tant que membre de l'équipe, je veux produire des images Docker reproductibles pour les composants de SkillGap afin de simplifier les tests et les déploiements.

Priorité : P0.

Critères d'acceptation :

- Chaque composant déployable possède une procédure de construction documentée.
- Les images sont construites automatiquement par le pipeline.
- Les images publiées possèdent des tags identifiables.
- Les configurations sensibles ne sont pas intégrées aux images.
- Les images sont publiées dans un registre autorisé après validation.

Coordination : DevOps/QA, avec contribution des leads Backend, Frontend et ML/MLOps.

## US-21. Déployer SkillGap sur Kubernetes

En tant que responsable technique, je veux déployer les composants de SkillGap sur un cluster Kubernetes afin de disposer d'un environnement reproductible pour les tests et les démonstrations.

Priorité : P0.

Critères d'acceptation :

- Les composants nécessaires sont déclarés dans les manifestes ou charts retenus.
- Les services communiquent selon l'architecture validée.
- Les configurations sont séparées des images.
- Les sondes de santé et les ressources CPU/RAM sont configurées.
- Les secrets ne sont pas stockés en clair dans le dépôt.
- La procédure de déploiement est documentée et reproductible.

Coordination : DevOps/QA et Tech Lead.

## US-22. Superviser les services et détecter les incidents

En tant que responsable technique, je veux consulter les métriques de SkillGap afin de détecter les problèmes de disponibilité et de performance.

Priorité : P0.

Critères d'acceptation :

- Les métriques principales des services sont collectées.
- Les tableaux de bord présentent la latence et les erreurs des API.
- L'état de santé des composants est observable.
- Les incidents importants sont identifiables dans les journaux ou les alertes configurées.
- Les métriques ML disponibles sont séparées des métriques d'infrastructure.

Coordination : DevOps/QA, avec contribution des autres développeurs.

## US-23. Sauvegarder et restaurer les données

En tant que responsable technique, je veux disposer d'une procédure de sauvegarde et de restauration de PostgreSQL afin de limiter les pertes de données.

Priorité : P1.

Critères d'acceptation :

- Une procédure de sauvegarde est documentée.
- Une sauvegarde est produite selon une fréquence définie.
- Les sauvegardes sont stockées hors du conteneur de base de données.
- Une restauration est testée dans un environnement approprié.
- Le résultat du test de restauration est documenté.

Coordination : DevOps/QA et Backend.

# EPIC 9. Extensions facultatives

## US-24. Consulter des ressources via un catalogue externe

En tant qu'apprenant, je veux accéder à des ressources issues d'un catalogue externe afin d'élargir les supports proposés dans mon parcours.

Priorité : P2.

Critères d'acceptation :

- L'intégration est activée uniquement si l'accès à l'API est autorisé.
- Les conditions d'utilisation de la source sont respectées.
- Les erreurs ou indisponibilités de l'API sont gérées.
- Le catalogue interne reste utilisable si l'intégration externe échoue.

Coordination : Backend et ML/MLOps.

## US-25. Recevoir des notifications

En tant qu'apprenant, je veux recevoir des notifications configurées afin de me rappeler les étapes de mon parcours.

Priorité : P2.

Critères d'acceptation :

- L'utilisateur choisit les notifications autorisées selon les options disponibles.
- Le système n'envoie pas de notification lorsque celles-ci sont désactivées.
- Les erreurs d'envoi sont journalisées.
- Les données sensibles ne sont pas incluses dans les notifications.

Coordination : Backend et Frontend.

# 3. Règles communes de validation

## Definition of Ready

Une user story est prête à être développée lorsque :

- Le besoin utilisateur est compris.
- Les critères d'acceptation sont suffisamment précis.
- Les dépendances connues sont identifiées.
- Les données et interfaces nécessaires sont définies.
- L'équipe a discuté et estimé le travail.

## Definition of Done

Une user story est terminée lorsque :

- Les critères d'acceptation sont respectés.
- Le code est relu et fusionné selon les règles du dépôt.
- Les tests requis passent.
- Les contrôles de sécurité pertinents sont réalisés.
- La documentation est mise à jour lorsque nécessaire.
- La fonctionnalité est intégrée dans l'environnement convenu.
- Aucun défaut bloquant connu ne subsiste.

# 4. Proposition pour le premier sprint

Le premier sprint doit produire un parcours utilisateur fonctionnel de bout en bout. Les éléments suivants constituent une proposition à valider en équipe.

1. US-03 : choisir un métier cible.
2. US-05 : préparer une première banque de questions.
3. US-06 : passer un QCM.
4. US-07 : calculer et afficher les résultats.
5. US-19 : mettre en place le socle initial de tests automatisés.

Les stories doivent être décomposées en tâches techniques lors de la planification, puis estimées par l'ensemble de l'équipe.

# 5. Décisions à valider avec l'équipe

- La liste des métiers et des compétences du premier MVP.
- Le nombre de questions et la méthode de notation des QCM.
- Les seuils utilisés pour identifier les compétences à améliorer.
- Le format du contrat REST entre Spring Boot et FastAPI.
- La stratégie initiale de recommandation et les données disponibles.
- Les critères d'évaluation et de promotion d'un modèle ML.
- L'environnement de démonstration et les objectifs du premier sprint.
