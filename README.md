# SkillGap

SkillGap est une application web qui aide un apprenant à évaluer ses compétences
par rapport à un métier cible. Après une évaluation par QCM, il peut consulter
ses écarts de compétences, recevoir des recommandations de ressources et suivre
un parcours d'apprentissage. Un administrateur gère les métiers, compétences,
questions, ressources et accès.

Le projet est développé par le groupe 5 du cours DevOps 2026 (IIR26-S1).

## Architecture

| Composant | Rôle |
| --- | --- |
| Angular | Interface de l'apprenant et de l'administrateur, servie par Nginx |
| Spring Boot 3 / Java 21 | API métier, authentification, évaluations et parcours |
| PostgreSQL | Persistance des données de l'application |
| FastAPI / Python | Service de recommandation utilisant un modèle ONNX |
| Redis | Cache des recommandations |
| MLflow | Suivi des expériences et des versions de modèles dans les workflows MLOps |

Dans la pile locale, Nginx relaie les requêtes `/api/` vers le backend. Le backend
communique avec le service ML, qui utilise Redis et le catalogue de ressources.
Les contrats sont disponibles dans [`docs/api-contracts/`](docs/api-contracts/).

## Prérequis

- Accès au dépôt privé de l'équipe et Git.
- Docker Engine ou Docker Desktop, avec le plugin Docker Compose, et un démon Docker démarré.
- OpenSSL pour générer le secret JWT local.
- Les ports locaux `4200`, `8080`, `8000`, `5432` et `6379` disponibles.
- Une connexion Internet pour récupérer les images et dépendances lors de la première construction.

Java, Node.js et Python ne sont pas nécessaires sur la machine hôte pour utiliser
Docker Compose : les images de construction et d'exécution les fournissent.

## Construire et lancer localement

1. Cloner le dépôt et entrer dans son répertoire :

   ```bash
   git clone https://github.com/iir26-S1/devops-2026-g1-projet-group-5.git
   cd devops-2026-g1-projet-group-5
   ```

2. Créer le fichier de configuration locale. Si `.env` existe déjà, le conserver
   et vérifier sa valeur au lieu de l'écraser :

   ```bash
   cp .env.example .env
   openssl rand -base64 32
   ```

   Copier la valeur générée dans `.env` après `SKILLGAP_JWT_SECRET=`. Le secret
   doit être encodé en Base64 et représenter au moins 32 octets. Ne pas partager
   ce fichier ni le committer.

3. Construire les images et démarrer les services :

   ```bash
   docker compose up --build -d
   docker compose ps
   ```

   Au premier démarrage, la construction et l'initialisation peuvent prendre
   plusieurs minutes. Compose attend que PostgreSQL, Redis, le service ML et le
   backend passent leurs contrôles de santé avant de démarrer leurs dépendants.

4. Ouvrir l'application : [http://localhost:4200](http://localhost:4200).
   Créer un compte, se connecter, choisir un métier et suivre le parcours
   d'évaluation et de recommandation.

Le profil Spring `local` est activé par défaut dans Compose : il charge des
questions de démonstration pour les compétences actives. Le catalogue et le
modèle ONNX fournis au service ML sont copiés dans son image. Cette configuration
et les identifiants de base de données de Compose sont destinés au développement
local.

### Vérifier les services

| Service | Adresse locale |
| --- | --- |
| Application | [http://localhost:4200](http://localhost:4200) |
| Santé du backend | [http://localhost:8080/api/v1/health](http://localhost:8080/api/v1/health) |
| Santé du service ML | [http://localhost:8000/api/v1/health](http://localhost:8000/api/v1/health) |
| PostgreSQL | `localhost:5432` |
| Redis | `localhost:6379` |

Le backend doit répondre avec un statut `UP` ; le service ML indique son état
et la version du modèle chargé. Pour consulter les journaux ou arrêter la pile :

```bash
docker compose logs -f
docker compose down
```

La commande `down` arrête les conteneurs sans supprimer le volume PostgreSQL.
En cas de problème, vérifier les ports, le secret dans `.env`, l'état des services
avec `docker compose ps` et les journaux avec `docker compose logs`.

Le [rapport de validation Compose](docs/deployment/compose-validation.md) décrit
les vérifications effectuées, la persistance et les limites du test.
Le [guide de staging Azure](docs/deployment/staging.md) décrit le déploiement
Kubernetes et les commandes de démarrage et d’arrêt.

## Tests et qualité

GitHub Actions exécute les contrôles des composants modifiés pour les push sur
`main` et les pull requests vers `main`. Les scans de sécurité utilisent Gitleaks
et Semgrep ; le backend est également analysé par SonarQube Cloud.

Pour exécuter les tests du backend sur l'hôte, installer Java 21 et Maven, puis :

```bash
cd backend
mvn -B test
```

Le test d'intégration de concurrence utilise Testcontainers et nécessite un
démon Docker accessible. Pour le frontend, installer Node.js 20, pnpm et Chrome
ou Chromium, puis :

```bash
cd frontend
pnpm install --frozen-lockfile
pnpm test --watch=false --browsers=ChromeHeadlessCI --code-coverage
pnpm run build
```

Depuis une exécution CI, télécharger les artefacts `*-test-reports` pour consulter
les résultats et les rapports de couverture des composants exécutés. L'analyse
du backend est consultable sur le [tableau de bord SonarQube](https://sonarcloud.io/dashboard?id=skillgap-team-5_skillgap-team-5).
Un composant ignoré par les filtres de chemins ne produit pas d'artefact pour
cette exécution. Les guides [MLOps](mlops/README.md) et [évaluation](mlops/evaluation/README.md)
détaillent les tests et commandes Python. Le contrôle d'évaluation CI utilise des
fixtures synthétiques ; il ne certifie pas les performances du modèle métier.

## Structure du dépôt

```text
frontend/        Interface Angular et configuration Nginx
backend/         API Spring Boot, tests et migration SQL
ml-service/      API FastAPI et modèle de recommandation
mlops/           Entraînement, suivi des expériences et évaluation des modèles
datasets/        Catalogue, jeux de données et schémas
infrastructure/  Emplacements prévus pour l'infrastructure et la supervision
docs/            Spécifications, backlog, architecture, contrats API et décisions
compose.yaml     Pile locale Docker Compose
```

Les répertoires d'orchestration et de supervision ne constituent pas à eux
seuls un déploiement opérationnel. Les travaux d'infrastructure, de déploiement
continu et de monitoring sont suivis dans les issues du dépôt.

## Documentation et suivi

- [Cahier des charges](docs/specifications/cahier-des-charges.md)
- [Backlog et user stories](docs/backlog/user-stories.md)
- [Tableau de suivi de l'équipe](https://github.com/orgs/iir26-S1/projects/1)
- [Architecture et diagrammes UML](docs/architecture/uml.md)
- [Maquettes Figma](https://www.figma.com/design/OdYsbo7wm7Ui7jj5Mryc0y)
- [Guide MLOps](mlops/README.md) et [guide d'évaluation des modèles](mlops/evaluation/README.md)
- [Documentation des données](datasets/README.md)

Le dépôt et le tableau GitHub sont privés : leur consultation nécessite les
autorisations de l'équipe.

### Migration pour une ancienne installation

Pour une base utilisée avec une ancienne version de la banque de questions
US-05, arrêter le backend et appliquer le [script de migration](backend/migrations/001-question-option-correctness.sql)
avant de le redémarrer. Sur une nouvelle base, Hibernate crée le schéma.
