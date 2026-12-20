#!/usr/bin/env sh
set -eu

cd "$(dirname "$0")"
docker compose up -d
echo "Keycloak is starting at http://localhost:${KEYCLOAK_PORT:-8080}"
