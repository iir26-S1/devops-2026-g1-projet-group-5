#!/usr/bin/env bash
set -euo pipefail

if [[ $(id -u) -ne 0 ]]; then
  printf '%s\n' 'This command requires root.' >&2
  exit 1
fi

case "${1:-}" in
  import)
    [[ $# -eq 1 ]] || exit 2
    gzip -d | /usr/local/bin/k3s ctr -n k8s.io images import -
    ;;
  deploy)
    [[ $# -eq 2 && "$2" =~ ^[0-9a-f]{40}$ ]] || exit 2
    sha=$2
    for app in ml-service backend frontend; do
      /usr/local/bin/k3s kubectl -n skillgap-staging set image "deployment/$app" "$app=ghcr.io/iir26-s1/skillgap-$app:$sha"
    done
    /usr/local/bin/k3s kubectl -n skillgap-staging set image deployment/frontend "wait-for-backend-dns=ghcr.io/iir26-s1/skillgap-frontend:$sha"
    for app in postgres redis ml-service backend frontend; do
      /usr/local/bin/k3s kubectl -n skillgap-staging rollout status "deployment/$app" --timeout=300s
    done
    curl --fail --silent --show-error --max-time 20 http://127.0.0.1:30080/api/v1/health
    printf '\n'
    ;;
  *)
    printf '%s\n' 'Unsupported staging command.' >&2
    exit 2
    ;;
esac
