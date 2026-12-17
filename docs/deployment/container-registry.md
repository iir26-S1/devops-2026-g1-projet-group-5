# Construction et publication des images

Le workflow [Container images](../../.github/workflows/container-images.yml) construit les images
`frontend`, `backend` et `ml-service`. Les pull requests ciblant `main` construisent les trois
images localement sur le runner lorsque leurs fichiers ou le workflow changent ; elles ne se
connectent pas au registre et ne publient rien.

La publication est désactivée tant que la variable GitHub `ACR_PUBLISH_ENABLED` n'est pas
définie à `true`. Une fois activée, elle est déclenchée par la fin d'une exécution réussie
du workflow `CI` pour un push sur `main`. Les images sont construites à partir du commit
exact de cette exécution. Tous les trois utilisent le SHA Git complet comme tag :

```text
<login-server>/skillgap/frontend:<commit-sha>
<login-server>/skillgap/backend:<commit-sha>
<login-server>/skillgap/ml-service:<commit-sha>
```

Le workflow construit toutes les images avant de commencer les pushes. Si un push échoue,
le job échoue et certains tags peuvent déjà exister : les trois images ne sont pas publiées
de manière atomique. Le résumé du job indique les images publiées lorsqu'il réussit. Les
tags par commit évitent de modifier un tag `latest`, mais ne remplacent pas une politique
d'immuabilité du registre. Une publication a lieu après chaque CI réussie sur `main`, y
compris pour une modification documentaire ; les coûts et l'espace disque du runner et du
registre doivent être suivis.

## Préparation Azure et GitHub

La création d'ACR et de l'identité Azure fait partie de la préparation de l'infrastructure.
Avant d'activer la publication :

1. Créer un Azure Container Registry dans la souscription et confirmer l'éligibilité de son
   niveau et de sa consommation à l'offre étudiante. Noter le **nom de ressource** ACR.
2. Configurer une identité fédérée GitHub Actions via Microsoft Entra ID ou une identité
   managée, avec un sujet limité au dépôt et à `refs/heads/main`. Lui attribuer uniquement
   le rôle `Reader` sur le registre pour lire sa configuration avec Azure CLI, ainsi que
   le rôle de publication adapté : `AcrPush` en mode RBAC ou `Container Registry Repository
   Writer` en mode RBAC + ABAC. Limiter les rôles au registre et aux dépôts nécessaires.
3. Dans les paramètres GitHub du dépôt, créer la variable `ACR_NAME` avec le nom de
   ressource du registre. Ajouter les secrets `AZURE_CLIENT_ID`, `AZURE_TENANT_ID` et
   `AZURE_SUBSCRIPTION_ID` correspondant à l'identité fédérée.
4. Vérifier que le runner `group5-azure` est en ligne et dispose de Docker, Python 3 et
   Azure CLI (`az`). Vérifier les droits Docker et l'espace disque disponible.
5. Définir la variable `ACR_PUBLISH_ENABLED` à `true` seulement après ces étapes. Sans
   cette activation, le job de publication apparaît comme ignoré dans GitHub Actions.
6. Déclencher ou relancer une exécution de `CI` sur `main`, puis vérifier le job
   `publish-main` et les trois tags dans ACR. Vérifier séparément que l'identité utilisée
   par AKS dispose du droit de lecture nécessaire avant le déploiement.

Le dépôt ne doit contenir ni mot de passe ACR ni jeton Azure. Le workflow utilise OIDC et
ne dépend pas du compte administrateur partagé d'ACR. Voir la documentation Microsoft sur
[OIDC avec GitHub Actions](https://learn.microsoft.com/azure/developer/github/connect-from-azure-openid-connect)
et les [modes d'authentification ACR](https://learn.microsoft.com/azure/container-registry/container-registry-authentication).

## Vérifications locales

Depuis la racine du dépôt, avec Docker disponible :

```bash
python3 -m unittest discover -s scripts/ci/tests -v
IMAGE_PREFIX=skillgap-ci IMAGE_TAG=$(git rev-parse HEAD) bash scripts/ci/container-images.sh build
```

La construction locale crée trois images sur le démon Docker courant et ne les publie pas.
Le script exige un SHA complet de 40 caractères pour éviter les tags ambigus.
