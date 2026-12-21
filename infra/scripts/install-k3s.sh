#!/usr/bin/env bash
set -euo pipefail

version='v1.35.12+k3s1'
installer_url='https://raw.githubusercontent.com/k3s-io/k3s/v1.35.12%2Bk3s1/install.sh'
installer=$(mktemp)
trap 'rm -f "$installer"' EXIT
curl --fail --silent --show-error --location "$installer_url" --output "$installer"
INSTALL_K3S_VERSION="$version" INSTALL_K3S_EXEC='server --disable traefik --disable servicelb --write-kubeconfig-mode 600' sh "$installer"
for ((attempt = 0; attempt < 60; attempt++)); do
  if k3s kubectl get nodes -o name 2>/dev/null | grep -q '^node/'; then
    k3s kubectl wait --for=condition=Ready node --all --timeout=300s
    exit 0
  fi
  sleep 5
done
printf '%s\n' 'K3s node did not register within five minutes.' >&2
exit 1
