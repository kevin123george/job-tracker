#!/usr/bin/env bash
# Walks through register -> login -> create application -> analyze with AI
# against a running instance (./gradlew run, on localhost:8080 by default).
#
# Usage:
#   ./scripts/try-it.sh
#   ./scripts/try-it.sh you@example.com "some password"
#   BASE_URL=http://localhost:8082 ./scripts/try-it.sh
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
EMAIL="${1:-demo-$(date +%s)@example.com}"
PASSWORD="${2:-correct horse battery staple}"

echo "== Registering $EMAIL =="
curl -s -X POST "$BASE_URL/register" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}"
echo
echo

echo "== Logging in =="
TOKEN=$(curl -s -X POST "$BASE_URL/login" -H 'Content-Type: application/json' \
  -d "{\"username\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" \
  | python3 -c "import json,sys; print(json.load(sys.stdin)['access_token'])")
echo "Token acquired."
echo

echo "== Creating an application with a job description =="
APP=$(curl -s -X POST "$BASE_URL/applications" -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"company":"Acme Corp","roleTitle":"Senior Backend Engineer","jobDescription":"We need a Senior Backend Engineer with 5+ years in Java and Micronaut or Spring Boot. Strong Postgres, Docker, and REST API skills required. Kubernetes experience a plus."}')
echo "$APP"
APP_ID=$(echo "$APP" | python3 -c "import json,sys; print(json.load(sys.stdin)['id'])")
echo

echo "== Analyzing with the local AI model (~10s) =="
curl -s -X POST "$BASE_URL/applications/$APP_ID/analyze" -H "Authorization: Bearer $TOKEN"
echo
echo

echo "== Listing applications =="
curl -s "$BASE_URL/applications" -H "Authorization: Bearer $TOKEN"
echo
echo

echo "Also open:"
echo "  $BASE_URL/           (the app itself)"
echo "  $BASE_URL/dashboard.html"
