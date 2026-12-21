# Container images

GitHub Actions builds the frontend, backend, and ML service images for pull requests without publishing them. Pushes to `main` publish to GitHub Container Registry (GHCR).

| Service | Image |
| --- | --- |
| Frontend | `ghcr.io/iir26-s1/skillgap-frontend` |
| Backend | `ghcr.io/iir26-s1/skillgap-backend` |
| ML service | `ghcr.io/iir26-s1/skillgap-ml-service` |

Each push to `main` publishes the full source commit SHA and `latest`. Use the SHA tag for reproducible deployments; `latest` tracks the most recent successful build of each image.

## Access

The publishing job authenticates with the repository's `GITHUB_TOKEN` and has `packages: write` permission. The images are private by default. Check the package settings to ensure this repository has access and that package visibility matches the team's requirements.

To pull a private image outside GitHub Actions, use a GitHub account with package access and a classic personal access token with `read:packages` permission:

```sh
echo "$GHCR_TOKEN" | docker login ghcr.io -u YOUR_GITHUB_USERNAME --password-stdin
docker pull ghcr.io/iir26-s1/skillgap-backend:<commit-sha>
```

Replace `<commit-sha>` with the full SHA of a successful push to `main`. A deployment environment that pulls private images also needs access to the package and registry credentials.

## Retention

After all three images are published successfully, CI keeps the 10 newest SHA-tagged versions of each package. It also protects the version tagged `latest`, versions with other tags, and untagged manifests. Older SHA-only versions are deleted, so deployment rollbacks must use a retained version. The repository's Actions token needs admin access to each package for cleanup; check Manage Actions access in package settings if retention fails.
