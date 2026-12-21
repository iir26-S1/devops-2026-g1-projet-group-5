#!/usr/bin/env bash
set -euo pipefail

command=${SSH_ORIGINAL_COMMAND:-}
if [[ "$command" == import ]]; then
  exec sudo -n /usr/local/sbin/skillgap-ci-root import
fi
if [[ "$command" =~ ^deploy\ ([0-9a-f]{40})$ ]]; then
  exec sudo -n /usr/local/sbin/skillgap-ci-root deploy "${BASH_REMATCH[1]}"
fi
printf '%s\n' 'Unsupported staging command.' >&2
exit 2
