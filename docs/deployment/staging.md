# Azure staging

Staging uses one Azure Linux VM running K3s, with PostgreSQL, Redis, ML, backend and frontend deployed in the `skillgap-staging` namespace. This is a single-node demonstration environment: it has no high availability, automated database backups or disaster recovery. The production frontend uses the same-origin API proxy.

The VM has no public application or Kubernetes API port. Access the application through an SSH tunnel; the network security group permits SSH only from the configured administrator IPv4 address and the CI VM's static IPv4 address. The CI key is restricted to image import and deployment commands. This protects credentials in transit to the VM, but only users with the SSH key and network access can open staging. PostgreSQL data is stored on the VM OS disk through the K3s local-path storage class. Deleting or replacing that VM or disk can lose data. Redis is an ephemeral cache.

## Prerequisites

- An authorized Azure subscription, Azure CLI login, Terraform 1.10 or later, kubectl, SSH and a permitted administrator public IP. The subscription must have `Microsoft.Compute`, `Microsoft.Network`, `Microsoft.ManagedIdentity` and `Microsoft.Authorization` registered and permissions to create a resource group, VM, managed identity, custom role and role assignment.
- Azure capacity and quota for the selected region and VM size. `Standard_B2s_v2` is the example; check available credits, regional pricing and VM eligibility before provisioning. Compute is billed while running. The disk and static public IP can still cost money when the VM is deallocated.
- For manual registry-based deployments, a GitHub account authorized to pull all three private GHCR packages and a classic personal access token with only the necessary `read:packages` permission. Never commit the token or application secrets. CI uses its short-lived `GITHUB_TOKEN` with `packages: read` to pull the published images; it transfers them to the node without storing a registry credential there. The initial validation used locally built images imported directly over SSH.
- A successful main-branch image build for the image SHA in `infra/kubernetes/staging/kustomization.yaml`. The repository Actions token must have access to all three packages.

## Provision

Copy `infra/staging/staging.example.tfvars` to a local untracked `.tfvars` file and replace every example value with the subscription ID, region, current administrator public IPv4 `/32`, CI runner public IPv4 `/32` and SSH public key. Review the plan before applying:

```sh
cd infra/staging
umask 077
terraform init
terraform plan -var-file=staging.tfvars -out=staging.tfplan
terraform apply staging.tfplan
terraform output
```

The default local state and its backups contain infrastructure metadata. Restrict their filesystem permissions, keep them private, back them up securely and coordinate access; do not commit it. For team use, configure a protected Azure Storage remote backend and state locking before sharing ownership. Automatic Azure provider registration is disabled; register only the required providers if missing. The plan creates a dedicated resource group, network, static public IP, VM, user-assigned identity and a VM-scoped custom role. The identity trusts GitHub OIDC for this repository's `main` branch and its `staging` environment and can read, start and deallocate the staging VM. Restrict the GitHub `staging` environment to the `main` branch.

## Install and deploy

Verify the VM SSH host fingerprint through a trusted Azure channel before connecting. From the repository root, install the pinned K3s release:

```sh
ssh skillgapadmin@STAGING_IP 'sudo bash -s' < infra/scripts/install-k3s.sh
```

Use an authenticated SSH session to the VM. Create the namespace, a `ghcr-pull` Docker registry secret and a `skillgap-secrets` generic secret with keys `postgres-password` and `jwt-secret`. The JWT secret must be Base64-encoded and represent at least 32 random bytes. In the initial staging deployment, application secrets were generated directly on the VM. Create secrets using a secure channel; avoid putting them in files, shell history, command arguments, Terraform state or Git. The same PostgreSQL password must be retained across restarts: replacing it does not change the existing database password.

Copy `infra/kubernetes/staging` to the VM and apply it with `sudo k3s kubectl apply -k <directory>`. Verify all five deployments with `sudo k3s kubectl -n skillgap-staging get pods,pvc` and `sudo k3s kubectl -n skillgap-staging rollout status deployment/<name>`. Check the API through the tunnel and exercise registration, target selection, assessment, curriculum and milestone persistence.

```sh
ssh -N -L 4200:127.0.0.1:30080 skillgapadmin@STAGING_IP
```

Open `http://localhost:4200`. If that local port is occupied, choose another local port; the tunnel encrypts the connection between the workstation and the VM. If your public IP changes, update `admin_cidr` through Terraform before reconnecting.

## Automated deployment and power controls

The **Deploy staging** workflow runs after a successful `CI` push to `main`, verifies that the commit is still the `main` head and has a successful CI run, then pulls the three GHCR images tagged with that full SHA. It imports the images through the restricted staging SSH account, updates the three application deployments and checks their rollouts and the backend health endpoint. It does not apply changes to the Kubernetes manifests; review and apply those separately. It skips deployment if the VM is deallocated. A manual **Deploy staging** dispatch on `main` is also available for a successful CI commit.

The **Staging power** workflow starts or deallocates the VM. After a start it requests a deployment of the current verified `main` commit. Both workflows use the separate `group5-azure` runner and share a concurrency group. The VM is never automatically started by a CI build, so a stopped environment stays stopped. If CI for the current `main` commit has not yet passed, the deployment fails rather than selecting an older image. Re-run **Deploy staging** after CI succeeds. A deployment failure is reported by GitHub Actions; roll back by explicitly deploying a previously verified retained image, not by assuming the failed rollout succeeded.

Terraform creates an Azure identity scoped to VM power operations. Set repository variable `STAGING_AZURE_CLIENT_ID` to its output, and `AZURE_TENANT_ID` and `AZURE_SUBSCRIPTION_ID` to the matching Azure values. Set `STAGING_HOST` and `STAGING_KNOWN_HOSTS` from the VM IP and a host key verified through Azure. Create a dedicated Ed25519 key and store its private half in the `staging` environment Actions secret `STAGING_DEPLOY_SSH_KEY`. Configure that environment to allow deployments only from `main`. Transfer the three CI access scripts from `infra/scripts/` to a trusted staging administrator, then run `sudo bash install-ci-access.sh` with the public key on standard input. This creates a `skillgapci` account with a forced command that accepts only image import or deployment of a full lowercase commit SHA. Restrict the staging network security group to the CI VM's static IP. Rotate the SSH key by replacing the GitHub secret and reinstalling the matching public key together.

Both workflows must be merged into `main` before their automatic and manual triggers are available. The staging VM was deallocated after initial validation. Check its current power state before use and deallocate it when it is not needed to avoid ongoing VM compute charges; storage and the static public IP may still be billed. The workflow reports VM power state, while deployment separately checks workload readiness. If the CI runner is offline, use Azure CLI or the Azure portal to start or deallocate the staging VM.

The repository uses GitHub's immutable OIDC subjects. The Azure credentials
include the GitHub owner and repository IDs for both the `main` branch and the
`staging` environment. For a different repository, read its subject prefix from
`gh api repos/OWNER/REPO/actions/oidc/customization/sub` before provisioning.

## Monitoring

See the [monitoring runbook](monitoring.md) for installation, private Grafana access and application logs.

## Validation status

On 2026-12-21, Terraform provisioned the staging VM and its restricted CI power identity in the Azure for Students subscription. A subsequent Terraform plan reported no changes. K3s v1.35.12+k3s1 was installed, all five deployments became ready, and PostgreSQL's local-path volume was bound.

The private GHCR packages could not be pulled with the available GitHub credential. For the initial validation, all three images were built locally from main commit `4d0cd09272266271aebe8f3fa87ab5aa8281027d`, imported into the node over SSH, and deployed with `local-` tags in the VM's copy of the Kustomize configuration. These are local builds, not the published GHCR digests. The checked-in Kustomization references the published SHA tags and requires the registry secret for a fresh pull. If locally imported images are removed by garbage collection or the node is replaced, import them again or configure registry access.

Through the SSH tunnel and frontend proxy, a test learner registered, chose a profession, completed a 10-question assessment, generated a two-milestone curriculum and completed one milestone. Playwright verified that the dashboard displayed the assessment and 50% progress. After deallocating and starting the VM through Azure CLI, all workloads recovered and the same learner's account, assessment and progress remained available. An initial restart exposed an Nginx DNS startup race; a frontend init container was added to wait for backend DNS. A second VM power cycle recovered all workloads and retained the learner's 50% progress. The CI runner's static IP can reach staging SSH. The dedicated CI key was verified to reject an arbitrary shell command and to import an image. The GitHub Actions workflows cannot be exercised until they are merged into `main`; their Azure identity, repository variables and main-only environment deployment SSH secret have been created, but an actual CI-triggered GHCR deployment has not yet been run.

The Compose validation noted a course recommendation unrelated to its target skill; recommendation quality is outside this infrastructure check.
