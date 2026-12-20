# Container images

GitHub Actions builds the frontend, backend, and ML service images for pull requests. Pull request builds are not published. Pushes to `main` publish images to Azure Container Registry (ACR).

## Registry and image names

Registry: `skillgapgroup5registry.azurecr.io` (Azure resource group `rg-devops-group5-ci`, Denmark East, Basic tier).

| Service | Image |
| --- | --- |
| Frontend | `skillgapgroup5registry.azurecr.io/skillgap-frontend` |
| Backend | `skillgapgroup5registry.azurecr.io/skillgap-backend` |
| ML service | `skillgapgroup5registry.azurecr.io/skillgap-ml-service` |

Each push to `main` publishes both the full source commit SHA and `latest`. Use the SHA tag for reproducible deployments; `latest` tracks the most recent successful main build.

## Access

The GitHub Actions workflow authenticates to Azure using OIDC. Its user-assigned managed identity has the `AcrPush` role scoped to this registry. Repository Actions variables `AZURE_CLIENT_ID`, `AZURE_TENANT_ID`, `AZURE_SUBSCRIPTION_ID`, and `ACR_NAME` identify that trust configuration. No registry password is stored in GitHub.

Team members need Azure access to the registry to pull private images. After authenticating with Azure CLI, sign in and pull an image:

```powershell
az login
az acr login --name skillgapgroup5registry
docker pull skillgapgroup5registry.azurecr.io/skillgap-backend:<commit-sha>
```

Replace `<commit-sha>` with the full SHA of a successful push to `main`. The registry admin account is disabled.
