# Staging monitoring

Prometheus scrapes HTTP probes and Kubernetes workload state every 15 seconds. Grafana provisions the **SkillGap staging** dashboard from Git. The monitoring workloads run on the existing staging VM and their services use ClusterIP.

The probes check the frontend, the backend through the frontend proxy, the backend directly, and the ML health endpoint. The dashboard shows probe availability, time to complete successful probes, failed probes over five minutes, unavailable deployment replicas, container restarts, storage claim status, and scraper status. The latency and failure panels describe synthetic requests issued inside staging. They do not measure traffic from users or prove that workflows requiring authentication work.

Kube-state-metrics watches deployments, pods and persistent volume claims in `skillgap-staging`. It reports Kubernetes object state. For a current look at node and pod CPU and memory, use the K3s Metrics API with `kubectl top node` and `kubectl -n skillgap-staging top pod`.

## Install or update

Start staging as described in the [staging runbook](staging.md). Apply the monitoring configuration from a trusted checkout, on the VM or from a workstation with an authorized Kubernetes context. The following commands use `kubectl`; on the VM use `sudo k3s kubectl` in its place. Deploy the application first, since monitoring uses its existing namespace and services.

Create a unique Grafana administrator password and store it in the team's password manager. Use Bash to enter it without echoing or passing it as a command-line argument:

```bash
read -rsp 'Grafana admin password: ' grafana_password
printf '\n'
printf '%s' "$grafana_password" | kubectl -n skillgap-staging create secret generic grafana-admin --from-file=password=/dev/stdin
unset grafana_password
```

Then apply the manifests and wait for readiness:

```sh
kubectl apply -k infra/kubernetes/monitoring
kubectl -n skillgap-staging rollout status deployment/prometheus --timeout=180s
kubectl -n skillgap-staging rollout status deployment/kube-state-metrics --timeout=180s
kubectl -n skillgap-staging rollout status deployment/grafana --timeout=180s
```

Reapply this directory when the dashboard or monitoring configuration changes. The existing application deployment workflow updates application images and leaves this configuration in place. Prometheus uses a 1 GiB local-path volume, with block retention of seven days or 512 MB, whichever comes first. Its data survives pod and VM restarts while the staging disk remains intact. Grafana rebuilds its local database from the configuration and admin secret after pod replacement. Dashboard changes belong in Git.

## Open the dashboard

On the staging VM, leave this command running in an SSH session:

```sh
sudo k3s kubectl -n skillgap-staging port-forward svc/grafana 3000:3000
```

From a second local terminal, open a tunnel:

```sh
ssh -N -L 3000:127.0.0.1:3000 skillgapadmin@STAGING_IP
```

Open `http://localhost:3000` and sign in as `admin` with the stored password. Allow at least two scrape intervals after installation. **Endpoint status** should show four healthy probes and **Scrape status** should show all targets. Verify that the latency chart has data and that the deployments show zero replica shortfall. Capture those panels for the submission. If Grafana reports a failed probe, compare the proxy probe with the backend probe and check the logs below. A failed scrape indicates missing probe or collector data.

## Inspect application logs

Use the authorized staging Kubernetes context to read stdout and stderr. The frontend logs HTTP requests through Nginx, the backend logs Spring Boot application events, and the ML service logs application events and Uvicorn requests.

```sh
kubectl -n skillgap-staging logs deployment/frontend --since=15m --timestamps
kubectl -n skillgap-staging logs deployment/backend --since=15m --timestamps
kubectl -n skillgap-staging logs deployment/ml-service --since=15m --timestamps
kubectl -n skillgap-staging logs deployment/backend --previous --timestamps
kubectl -n skillgap-staging logs deployment/ml-service --follow --since=5m --timestamps
```

Use `--previous` after a container restart to read its last instance if Kubernetes still has it. Kubelet rotates local logs and pod replacement can remove them. Review output for request data before including it in submission evidence.

## Demo evidence

On 2026-12-22, the monitoring stack ran on Azure staging. All four HTTP probes
were healthy, both volume claims were bound, and the frontend, backend and
ML service logs were accessible through Kubernetes.

![SkillGap staging dashboard showing the four healthy probes, probe latency and Kubernetes workload status](monitoring-dashboard.png)
