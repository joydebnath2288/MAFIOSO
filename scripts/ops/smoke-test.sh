#!/usr/bin/env bash
# =============================================================================
# MAFIOSO End-to-End Production/Staging Smoke Test Suite
# Usage: BASE_URL=https://app.mafioso-edu.example ./scripts/ops/smoke-test.sh
# =============================================================================
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost}"
BASE_URL="${BASE_URL%/}"
CURL_FLAGS=(-sS --max-time 15)
if [[ "${INSECURE_TLS:-false}" == "true" ]]; then
  CURL_FLAGS+=(-k)
fi

PASS_COUNT=0
FAIL_COUNT=0

pass() {
  PASS_COUNT=$((PASS_COUNT + 1))
  printf "[PASS] %s\n" "$1"
}

fail() {
  FAIL_COUNT=$((FAIL_COUNT + 1))
  printf "[FAIL] %s\n" "$1" >&2
}

http_status() {
  local method="$1"
  local path="$2"
  shift 2
  curl "${CURL_FLAGS[@]}" -o /dev/null -w "%{http_code}" -X "${method}" "$@" "${BASE_URL}${path}"
}

check_status() {
  local label="$1"
  local expected="$2"
  local method="$3"
  local path="$4"
  shift 4
  local actual
  actual="$(http_status "${method}" "${path}" "$@")"
  if [[ "${actual}" == "${expected}" ]]; then
    pass "${label} (HTTP ${actual})"
  else
    fail "${label}: expected HTTP ${expected}, got ${actual}"
  fi
}

echo "=== MAFIOSO Smoke Test Suite (${BASE_URL}) ==="

# 1. Public SPA routes & fallback
check_status "Landing page / returns 200" "200" "GET" "/"
check_status "Public universities page /universities returns 200" "200" "GET" "/universities"
check_status "Public scholarships page /scholarships returns 200" "200" "GET" "/scholarships"
check_status "SPA fallback /nonexistent-spa-route returns 200" "200" "GET" "/nonexistent-spa-route"

# 2. Health & Database health endpoints
HEALTH_JSON="$(curl "${CURL_FLAGS[@]}" "${BASE_URL}/api/v1/health")"
if echo "${HEALTH_JSON}" | grep -q '"status":"UP"'; then
  pass "/api/v1/health returns UP"
else
  fail "/api/v1/health did not return UP: ${HEALTH_JSON}"
fi

DB_HEALTH_JSON="$(curl "${CURL_FLAGS[@]}" "${BASE_URL}/api/v1/health/database")"
if echo "${DB_HEALTH_JSON}" | grep -q '"status":"UP"'; then
  pass "/api/v1/health/database returns UP"
else
  fail "/api/v1/health/database did not return UP: ${DB_HEALTH_JSON}"
fi

# 3. Authentication enforcement
check_status "Unauthenticated /api/v1/student/dashboard returns 401" "401" "GET" "/api/v1/student/dashboard"
check_status "Unauthenticated /api/v1/admin/dashboard returns 401" "401" "GET" "/api/v1/admin/dashboard"
check_status "Unauthenticated /api/v1/consultant/dashboard returns 401" "401" "GET" "/api/v1/consultant/dashboard"

# 4. CSRF protection enforcement
check_status "POST /api/v1/auth/login without CSRF returns 403" "403" "POST" "/api/v1/auth/login" \
  -H "Content-Type: application/json" -d '{"email":"nobody@example.com","password":"wrong"}'

COOKIE_JAR="$(mktemp)"
trap 'rm -f "${COOKIE_JAR}"' EXIT
curl "${CURL_FLAGS[@]}" -c "${COOKIE_JAR}" "${BASE_URL}/api/v1/auth/csrf" >/dev/null
check_status "POST /api/v1/auth/login with invalid CSRF returns 403" "403" "POST" "/api/v1/auth/login" \
  -b "${COOKIE_JAR}" -H "Content-Type: application/json" -H "X-CSRF-Token: invalid-csrf-token" \
  -d '{"email":"nobody@example.com","password":"wrong"}'

# 5. Security headers check on Nginx response
HEADERS="$(curl "${CURL_FLAGS[@]}" -D - -o /dev/null "${BASE_URL}/")"
for hdr in "X-Frame-Options" "X-Content-Type-Options" "Referrer-Policy"; do
  if echo "${HEADERS}" | grep -qi "^${hdr}:"; then
    pass "Security header present: ${hdr}"
  else
    fail "Missing security header: ${hdr}"
  fi
done

if [[ "${BASE_URL}" == https://* || "${REQUIRE_PROD_HEADERS:-false}" == "true" ]]; then
  for hdr in "Strict-Transport-Security" "Content-Security-Policy"; do
    if echo "${HEADERS}" | grep -qi "^${hdr}:"; then
      pass "HTTPS production header present: ${hdr}"
    else
      fail "Missing HTTPS production header: ${hdr}"
    fi
  done
fi

if echo "${HEADERS}" | grep -qiE '^Server:.*(Apache|Tomcat|Coyote|nginx/[0-9])'; then
  fail "Server header leaks software version: $(echo "${HEADERS}" | grep -i '^Server:')"
else
  pass "Server header does not expose Tomcat or Nginx version"
fi

# 6. Public UK directory endpoints return valid JSON
UNIV_JSON="$(curl "${CURL_FLAGS[@]}" "${BASE_URL}/api/v1/public/universities")"
if echo "${UNIV_JSON}" | grep -q '"success":true'; then
  pass "/api/v1/public/universities returns valid JSON"
else
  fail "/api/v1/public/universities invalid payload"
fi

SCHOL_JSON="$(curl "${CURL_FLAGS[@]}" "${BASE_URL}/api/v1/public/scholarships")"
if echo "${SCHOL_JSON}" | grep -q '"success":true'; then
  pass "/api/v1/public/scholarships returns valid JSON"
else
  fail "/api/v1/public/scholarships invalid payload"
fi

echo "=== Summary: ${PASS_COUNT} passed, ${FAIL_COUNT} failed ==="
[[ "${FAIL_COUNT}" -eq 0 ]]
