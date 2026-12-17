#!/usr/bin/env bash
set -euo pipefail

: "${IMAGE_PREFIX:?IMAGE_PREFIX is required}"
: "${IMAGE_TAG:?IMAGE_TAG is required}"

if [[ ! "$IMAGE_TAG" =~ ^[0-9a-f]{40}$ ]]; then
  echo 'IMAGE_TAG must be a full commit SHA.' >&2
  exit 1
fi

case "${1:-}" in
  build)
    docker build --file frontend/Dockerfile --tag "$IMAGE_PREFIX/frontend:$IMAGE_TAG" frontend
    docker build --file backend/Dockerfile --tag "$IMAGE_PREFIX/backend:$IMAGE_TAG" backend
    docker build --file ml-service/Dockerfile --tag "$IMAGE_PREFIX/ml-service:$IMAGE_TAG" .
    ;;
  push)
    for image in frontend backend ml-service; do
      docker push "$IMAGE_PREFIX/$image:$IMAGE_TAG"
    done
    ;;
  *)
    echo 'Usage: container-images.sh build|push' >&2
    exit 2
    ;;
esac
