# Cahier des Charges - Projet SkillGap

## 1. Identification du Projet

- **Titre du projet** : SkillGap
- **Sous-titre** : Plateforme intelligente d'évaluation et de comblement des écarts de compétences professionnelles
- **Équipe** : Groupe 5 - DevOps 2026 (IIR26-S1)
- **Dépôt officiel** : `https://github.com/iir26-S1/devops-2026-g1-projet-group-5`

---

## 2. Description Synthétique

SkillGap est une application web full-stack conçue pour mesurer objectivement les compétences techniques d'un apprenant par rapport aux exigences réelles d'un métier cible (notamment DevOps Engineer, Cloud Architect, Full-Stack Developer). 

À l'issue d'un questionnaire d'évaluation adaptatif (QCM), la plateforme calcule les écarts de compétences (skill gaps) et sollicite un service de Machine Learning dédié pour recommander un parcours d'apprentissage personnalisé et ordonné, adapté au profil et aux lacunes constatées. L'ensemble de la solution est déployé, supervisé et maintenu selon une chaîne DevOps industrielle automatisée.

---

## 3. Contexte et Problématique

### 3.1 Contexte
Dans les métiers de l'ingénierie logicielle et des infrastructures cloud, l'évolution rapide des technologies crée une disparité grandissante entre les connaissances acquises lors des cursus académiques et les compétences exigées par le marché de l'emploi.

### 3.2 Problématique
- Comment évaluer de manière fiable, granulaire et objective les compétences réelles d'un candidat ou apprenant sur un rôle technique ?
- Comment transformer un diagnostic d'échec en un plan d'action d'apprentissage individualisé, structuré selon les dépendances et prérequis entre compétences ?
- Comment concevoir cette solution selon les standards modernes du génie logiciel et du DevOps (haute disponibilité, résilience, livraison continue et observabilité) ?

---

## 4. Objectifs du Projet

### 4.1 Objectifs Fonctionnels
1. **Référentiel dynamique** : Structurer une taxonomie métier-compétences avec des niveaux de maîtrise cibles (niveaux 1 à 5).
2. **Diagnostic objectif** : Fournir une évaluation par QCM ciblée permettant d'estimer avec précision le niveau observé par compétence.
3. **Moteur d'inférence ML** : Calculer les priorités de comblement et générer un curriculum d'apprentissage personnalisé.
4. **Suivi d'avancement** : Permettre à l'apprenant de marquer sa progression et de comparer ses résultats lors de réévaluations périodiques (radar charts).

### 4.2 Objectifs Techniques et DevOps
1. **Architecture micro-modulaire** : Découpler le frontend, le backend métier et le service d'inférence ML.
2. **Contract-First** : Aligner toutes les interfaces de communication sur des spécifications OpenAPI 3.0 strictes.
3. **Pipeline CI/CD complet** : Automatiser la compilation, les tests unitaires et d'intégration, l'analyse statique de code (SonarQube) et le déploiement.
4. **Conteneurisation et Orchestration** : Packager les services en images Docker multi-stage et orchestrer les conteneurs avec Kubernetes.
5. **Infrastructure as Code (IaC)** : Définir et provisionner l'environnement avec Terraform.
6. **Observabilité** : Monitorer les métriques système et métier avec Prometheus et Grafana, et centraliser les journaux avec une stack de logging (ELK).

---

## 5. Cibles et Rôles Utilisateurs

1. **Apprenant / Candidat** :
   - Sélectionne un métier cible.
   - Passe les évaluations QCM.
   - Consulte son rapport de compétences et ses recommandations de cours.
   - Suit sa progression dans son parcours d'apprentissage.
2. **Administrateur Pédagogique** :
   - Gère le catalogue des métiers et compétences.
   - Administre la banque de questions et le barème.
   - Maintient le catalogue de ressources pédagogiques.
3. **Ingénieur MLOps / DevOps** :
   - Entraîne, évalue et versionne les modèles de recommandation.
   - Maintient l'infrastructure, les pipelines CI/CD et la supervision.

---

## 6. Périmètre Fonctionnel

### 6.1 Périmètre MVP (Priorité P0 - Échéance 10 Décembre)
- **Gestion des comptes** : Inscription, authentification sécurisée par JWT, gestion du profil.
- **Référentiel métiers & compétences** : Consultation et sélection d'un métier cible (US-03, US-04).
- **Moteur d'évaluation (QCM)** : Génération de session d'évaluation, soumission des réponses, scoring par compétence (US-05, US-06, US-07).
- **Moteur de recommandation ML** : Inférence des lacunes prioritaires et génération du parcours personnalisé (US-08, US-10).
- **Résilience** : Mécanisme de repli déterministe en cas d'indisponibilité du service ML (US-09).
- **Suivi basique** : Validation de l'avancement des modules recommandés (US-11).
- **Socle MLOps** : Traçabilité des versions de modèles et validation automatique avant mise en service (US-16, US-17).

### 6.2 Évolutions Futures (Priorité P1 / P2)
- Tableau de bord analytique avancé avec historique comparatif (US-12, US-13).
- Gouvernance des utilisateurs par attribution des rôles fixes `LEARNER` et `ADMIN`, invalidation des sessions obsolètes et journal d'audit immuable (US-15); les rôles dynamiques et matrices de permissions sont hors périmètre.
- Exportation de rapports de compétences certifiés en format PDF.

---

## 7. Architecture Technique

### 7.1 Composants Applicatifs
- **Frontend** : Angular (TypeScript strict, composants autonomes, responsive design).
- **Backend Métier** : Spring Boot 3 (Java 21, Spring Security JWT, Spring Data JPA).
- **Base de données relationnelle** : PostgreSQL pour la persistance des utilisateurs, questions, évaluations et historiques.
- **Service Machine Learning** : FastAPI (Python 3.11, scikit-learn, Pydantic) pour l'inférence des recommandations et le calcul des scores de lacunes.

### 7.2 Flux de Données et Communication
- Le frontend communique exclusivement avec le backend Spring Boot via des requêtes REST/JSON préfixées par `/api/v1/`.
- Le backend Spring Boot interroge le service ML FastAPI via HTTP REST interne pour le calcul des prédictions.
- Toutes les signatures d'API sont régies par les contrats OpenAPI dans `docs/api-contracts/`.

---

## 8. Exigences DevOps et Cycle de Vie

### 8.1 Gestion du Code Source et Gouvernance
- Dépôt privé GitHub de l'équipe : `iir26-S1/devops-2026-g1-projet-group-5`.
- Stratégie de branches : `main` protégée, branches de travail (`feat/`, `fix/`, `docs/`, `chore/`).
- Conventions : Conventional Commits obligatoires, Pull Requests relues et validées par un pair avant merge.
- Contrôle strict anti-slop IA défini dans `AGENTS.md`.

### 8.2 Intégration Continue (CI)
- Outil : GitHub Actions.
- Déclenchement automatique à chaque push et pull request vers `main`.
- Étapes :
  - Validation sémantique du titre de la PR et liaison avec une issue GitHub.
  - Détection sélective des composants modifiés via filtre de chemins.
  - Exécution des tests unitaires et d'intégration (Spring Boot, Angular, FastAPI).
  - Génération des rapports de couverture de tests.
  - Analyse de la qualité et de la sécurité du code avec SonarQube.

### 8.3 Conteneurisation et Orchestration
- Dockerfiles multi-stage pour chaque service (optimisation de taille et sécurité).
- Publication des images sur GitHub Container Registry (GHCR).
- Fichier `compose.yaml` pour l'exécution complète de l'application en environnement local (frontend, backend, ml-service, base de données).
- Manifestes Kubernetes pour le déploiement sur cluster (Deployments, Services, ConfigMaps, Secrets, Ingress, probes liveness/readiness).

### 8.4 Infrastructure as Code (IaC) et Déploiement Continu (CD)
- Terraform pour le provisionnement de l'infrastructure cloud et réseau.
- Pipeline CD automatisé déployant l'application conteneurisée sur environnement de test/production suite à la validation de la branche principale.

### 8.5 Observabilité et Monitoring
- **Métriques** : Prometheus pour la collecte des métriques système et applicatives (latence, taux d'erreurs, requêtes/sec).
- **Visualisation** : Dashboards Grafana pour le suivi en temps réel des indicateurs clés de performance (KPIs).
- **Logging** : Centralisation et indexation des journaux d'événements avec la stack ELK (Elasticsearch, Logstash, Kibana).

---

## 9. Calendrier et Jalons Prévisionnels

| Échéance | Jalon | Livrables Attendus |
| :--- | :--- | :--- |
| **07 Novembre** | Sujet & Cahier des charges | Validation du sujet, cahier des charges officiel, backlog initial sur GitHub Issues. |
| **10 Décembre** | Planification & Conception | Spécifications fonctionnelles/techniques détaillées, maquettes Figma des US principales, backlog finalisé avec estimations, plan des sprints. |
| **21 Décembre** | Livraison Finale & Évaluation | Rapport final exhaustif, chaîne DevOps complète déployée et opérationnelle (CI/CD, Docker, K8s, Terraform, Monitoring, Logging), état final du dépôt GitHub. |
