#!/usr/bin/env bash
set -euo pipefail

[[ $(id -u) -eq 0 ]] || { printf '%s\n' 'Run as root.' >&2; exit 1; }
read -r public_key
[[ "$public_key" =~ ^ssh-ed25519\ [A-Za-z0-9+/=]+([[:space:]].*)?$ ]] || {
  printf '%s\n' 'Expected an Ed25519 public key.' >&2
  exit 1
}
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
if ! id skillgapci >/dev/null 2>&1; then
  useradd -m -d /var/lib/skillgapci -s /bin/bash -p '*' skillgapci
fi
install -d -o root -g root -m 755 /var/lib/skillgapci /var/lib/skillgapci/.ssh
printf 'restrict,command="/usr/local/sbin/skillgap-ci-gate" %s\n' "$public_key" > /var/lib/skillgapci/.ssh/authorized_keys
chown root:root /var/lib/skillgapci/.ssh/authorized_keys
chmod 644 /var/lib/skillgapci/.ssh/authorized_keys
install -o root -g root -m 755 "$script_dir/ci-ssh-gate.sh" /usr/local/sbin/skillgap-ci-gate
install -o root -g root -m 755 "$script_dir/ci-remote-root.sh" /usr/local/sbin/skillgap-ci-root
sudoers=$(mktemp)
trap 'rm -f "$sudoers"' EXIT
printf '%s\n' 'skillgapci ALL=(root) NOPASSWD: /usr/local/sbin/skillgap-ci-root' > "$sudoers"
visudo -cf "$sudoers" >/dev/null
install -o root -g root -m 440 "$sudoers" /etc/sudoers.d/skillgap-ci
