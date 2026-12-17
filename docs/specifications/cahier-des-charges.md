# Cahier des Charges - Projet SkillGap

## 1. Identification du Projet

- **Titre du projet** : SkillGap
- **Sous-titre** : Plateforme intelligente d'évaluation et de comblement des écarts de compétences professionnelles
- **Équipe** : Groupe 5 - DevOps 2026 (IIR26-S1)
- **Dépôt officiel** : `https://github.com/iir26-S1/devops-2026-g1-projet-group-5`
- **État de référence** : `main` au 17 décembre 2026. Ce document distingue les éléments présents dans le dépôt des objectifs à réaliser ou à vérifier.

---

## 2. Description Synthétique

SkillGap est une application web conçue pour évaluer les compétences techniques d'un apprenant par rapport aux exigences d'un métier cible, notamment DevOps Engineer, Cloud Architect ou Full-Stack Developer.

À l'issue d'une évaluation par QCM, la plateforme calcule les écarts de compétences (skill gaps) et sollicite un service de Machine Learning pour recommander un parcours adapté au profil et aux lacunes constatées. Le projet vise une chaîne DevOps couvrant l'intégration, le déploiement et la supervision ; son état et les travaux restants sont précisés dans la section 8.

---

## 3. Contexte et Problématique

### 3.1 Contexte
Dans les métiers de l'ingénierie logicielle et des infrastructures cloud, l'évolution rapide des technologies crée une disparité grandissante entre les connaissances acquises lors des cursus académiques et les compétences exigées par le marché de l'emploi.

### 3.2 Problématique
- Comment évaluer de manière fiable, granulaire et objective les compétences réelles d'un candidat ou apprenant sur un rôle technique ?
- Comment transformer un diagnostic en un parcours d'apprentissage individualisé et organisé ?
- Comment concevoir cette solution selon les standards modernes du génie logiciel et du DevOps (haute disponibilité, résilience, livraison continue et observabilité) ?

---

## 4. Objectifs du Projet

### 4.1 Objectifs Fonctionnels
1. **Référentiel dynamique** : Structurer une taxonomie métier-compétences avec des niveaux de maîtrise cibles (niveaux 1 à 5).
2. **Diagnostic** : Fournir une évaluation par QCM ciblée permettant d'estimer un niveau observé par compétence selon le barème défini.
3. **Moteur d'inférence ML** : Calculer les priorités de comblement et générer un curriculum d'apprentissage personnalisé.
4. **Suivi d'avancement** : Permettre à l'apprenant de marquer sa progression. La comparaison des résultats et les visualisations d'évolution constituent des évolutions prévues.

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
- **Moteur de recommandation ML** : Recommandations à partir des résultats et génération du parcours personnalisé (US-08, US-10). Les étapes sont ordonnées par difficulté, puis par nom de compétence et titre ; le catalogue ne définit pas de graphe de dépendances entre compétences.
- **Disponibilité** : En cas d'indisponibilité du service ML, une erreur explicite permet à l'apprenant de réessayer ; aucune recommandation de substitution n'est produite (US-09).
- **Suivi basique** : Validation de l'avancement des modules recommandés et restitution de leur date de complétion (US-11). La PR associée est intégrée à `main`.
- **Socle MLOps** : Traçabilité des expériences et des versions de modèles, et mécanisme d'évaluation (US-16, US-17). Le contrôle CI existant utilise des données synthétiques et ne certifie pas un modèle de production.
- **Gouvernance des accès** : Attribution des rôles fixes `LEARNER` et `ADMIN`, invalidation des sessions obsolètes après un changement de rôle et journal d'audit (US-15).

### 6.2 Évolutions Futures (Priorité P1 / P2)
- Tableau de bord analytique avancé avec historique comparatif (US-12, US-13).
- Les rôles dynamiques et matrices de permissions ne font pas partie du périmètre actuel.
- Exportation de rapports de compétences certifiés en format PDF.

---

## 7. Architecture Technique

### 7.1 Composants Applicatifs
- **Frontend** : Angular (TypeScript strict, composants autonomes, responsive design).
- **Backend Métier** : Spring Boot 3 (Java 21, Spring Security JWT, Spring Data JPA).
- **Base de données relationnelle** : PostgreSQL pour la persistance des utilisateurs, questions, évaluations et historiques.
- **Service Machine Learning** : FastAPI (Python 3.11, Pydantic et modèle ONNX) pour l'inférence des recommandations ; les workflows MLOps couvrent l'entraînement et l'évaluation.
- **Redis** : Cache utilisé par le service de recommandation.

### 7.2 Flux de Données et Communication
- Le frontend communique avec le backend Spring Boot via des requêtes REST/JSON préfixées par `/api/v1/` ; dans Compose, Nginx sert l'interface et relaie ces requêtes vers le backend.
- Le backend Spring Boot interroge le service ML FastAPI via HTTP REST interne pour le calcul des prédictions.
- Toutes les signatures d'API sont régies par les contrats OpenAPI dans `docs/api-contracts/`.
- Les diagrammes de conception sont disponibles dans [`docs/architecture/`](../architecture/) et les maquettes principales dans le [fichier Figma de l'équipe](https://www.figma.com/design/OdYsbo7wm7Ui7jj5Mryc0y). Les documents de conception peuvent contenir des éléments cibles ; leur état doit être vérifié par rapport au code.

---

## 8. Exigences DevOps et Cycle de Vie

### 8.1 Gestion du Code Source et Gouvernance
- Dépôt privé GitHub de l'équipe : `iir26-S1/devops-2026-g1-projet-group-5`.
- Stratégie de branches : `main` protégée, branches de travail (`feat/`, `fix/`, `docs/`, `chore/`).
- Conventions : Conventional Commits obligatoires, Pull Requests relues et validées par un pair avant merge.
- Contrôle strict anti-slop IA défini dans `AGENTS.md`.

### 8.2 Intégration Continue (CI)
- Outil : GitHub Actions.
- Déclenchement automatique pour les push sur `main` et les pull requests ciblant `main`.
- Étapes :
  - Validation sémantique du titre de la PR et liaison avec une issue GitHub.
  - Détection sélective des composants modifiés via filtre de chemins.
  - Exécution des tests unitaires et d'intégration (Spring Boot, Angular, FastAPI).
  - Tests et rapport JaCoCo côté backend ; la collecte et la publication des rapports de tests et de couverture pour les composants restent à compléter et à vérifier.
  - Scans de sécurité Gitleaks et Semgrep. Une étape Sonar est prévue sous condition de configuration ; son exécution et ses résultats restent à vérifier.

### 8.3 Conteneurisation et Orchestration
- Le dépôt contient un Dockerfile par service applicatif et un fichier `compose.yaml` pour l'environnement local : frontend, backend, service ML, PostgreSQL et Redis.
- L'exécution de la pile complète dans un environnement propre reste à vérifier.
- **À réaliser** : construction et publication automatisées des images versionnées sur un registre tel que GHCR.
- **À réaliser** : configuration Kubernetes pour le déploiement (workloads, services, configuration, secrets et sondes de santé).

### 8.4 Infrastructure as Code (IaC) et Déploiement Continu (CD)
- **À réaliser** : infrastructure décrite en code, par exemple avec Terraform, pour provisionner l'environnement retenu.
- **À réaliser** : pipeline CD et scripts déployant l'application dans un environnement de test ou de production, avec documentation de la procédure et de l'accès.

### 8.5 Observabilité et Monitoring
- **À réaliser - métriques** : collecte des métriques système et applicatives, par exemple avec Prometheus.
- **À réaliser - visualisation** : tableaux de bord des indicateurs clés, par exemple avec Grafana.
- **À réaliser - journaux** : accès aux logs applicatifs et configuration de leur centralisation, par exemple avec la stack ELK.

---

## 9. Calendrier et Jalons Prévisionnels

| Échéance | Jalon | Livrables Attendus |
| :--- | :--- | :--- |
| **07 Novembre** | Sujet & Cahier des charges | Validation du sujet, cahier des charges officiel, backlog initial sur GitHub Issues. |
| **10 Décembre** | Planification & Conception | Spécifications fonctionnelles/techniques détaillées, maquettes Figma des US principales, backlog finalisé avec estimations, plan des sprints. |
| **21 Décembre** | Livraison Finale & Évaluation | Rapport final exhaustif, chaîne DevOps complète déployée et opérationnelle (CI/CD, Docker, K8s, Terraform, Monitoring, Logging), état final du dépôt GitHub. |
