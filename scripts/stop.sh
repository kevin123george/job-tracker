#!/usr/bin/env bash
# Stops the Micronaut app's Gradle daemon and the Postgres container.
# Pass -v to also wipe the Postgres data volume.
set -euo pipefail
cd "$(dirname "$0")/.."

./gradlew --stop
docker compose down "$@"
