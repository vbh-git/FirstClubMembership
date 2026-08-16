#!/usr/bin/env bash
# End-to-end membership demo against a running server (default http://localhost:8080).
# Run:  ./scripts/e2e-demo.sh [baseUrl]
#
# Flow (uses the TEST_YEARLY plan, duration 600s, so the whole demo runs in ~10 min):
#   1. create user
#   2. subscribe to TEST_YEARLY            -> SILVER / ACTIVE (endDate = now + 600s)
#   3. replay the same subscribe call      -> same membership (idempotency)
#   4. benefits at SILVER                  -> FREE_DELIVERY, DISCOUNT 5
#   5. orders 1..3 (30s order window)      -> instant upgrade to GOLD
#   6. orders 4..5                         -> instant upgrade to PLATINUM
#   7. tier evaluate                       -> computedTier PLATINUM
#   8. benefits at PLATINUM                -> DISCOUNT 15, PRIORITY_SUPPORT, EXCLUSIVE_DEALS
#   9. wait ~45s (window rolls off)        -> scheduler downgrades to SILVER
#  10. wait until 600s elapsed             -> scheduler expires the membership
#  11. benefits after expiry               -> 403
#
# If TEST_YEARLY is missing, delete ./data and restart the server so the seed re-runs.

set -uo pipefail

BASE="${1:-http://localhost:8080}/api/v1"
FAILURES=0

# req METHOD URL [curl args...] -> sets HTTP_CODE and BODY
req() {
  local method=$1 url=$2
  shift 2
  local out
  out=$(curl -s -w $'\n%{http_code}' -X "$method" "$url" "$@")
  HTTP_CODE="${out##*$'\n'}"
  BODY="${out%$'\n'*}"
}

jget() { python3 -c 'import json,sys;d=json.load(sys.stdin);print(d'"$1"')' 2>/dev/null; }

check() { # check <label> <expected> <actual>
  if [ "$2" = "$3" ]; then echo "  PASS: $1 ($2)"; else echo "  FAIL: $1 (expected=$2 actual=$3)"; FAILURES=$((FAILURES+1)); fi
}

contains() { # contains <haystack> <needle> <label>
  if printf '%s' "$1" | grep -q "$2"; then echo "  PASS: $3"; else echo "  FAIL: $3 (missing $2)"; FAILURES=$((FAILURES+1)); fi
}

step() { echo; echo "== $1 =="; }

req GET "$BASE/plans"
if ! printf '%s' "$BODY" | grep -q TEST_YEARLY; then
  echo "ERROR: TEST_YEARLY plan not found in the DB."
  echo "Delete the ./data directory and restart the server so the seed re-runs, then retry."
  exit 1
fi

step "1. Create user"
TS=$(date +%s)
req POST "$BASE/users" -H 'Content-Type: application/json' -d "{\"name\":\"Demo User\",\"email\":\"demo$TS@test.com\"}"
check "create user http 201" 201 "$HTTP_CODE"
USER_ID=$(echo "$BODY" | jget '["id"]')
echo "  -> userId=$USER_ID"

step "2. Subscribe to TEST_YEARLY (600s plan)"
req POST "$BASE/memberships" -H 'Content-Type: application/json' -H 'Idempotency-Key: demo-sub-1' \
  -d "{\"userId\":$USER_ID,\"planId\":6}"
check "subscribe http 201" 201 "$HTTP_CODE"
MEM_ID=$(echo "$BODY" | jget '["membershipId"]')
check "initial tier SILVER" SILVER "$(echo "$BODY" | jget '["tier"]')"
check "status ACTIVE" ACTIVE "$(echo "$BODY" | jget '["status"]')"
echo "  -> membershipId=$MEM_ID endDate=$(echo "$BODY" | jget '["endDate"]')"

step "3. Replay same subscribe call (idempotency)"
req POST "$BASE/memberships" -H 'Content-Type: application/json' -H 'Idempotency-Key: demo-sub-1' \
  -d "{\"userId\":$USER_ID,\"planId\":6}"
check "replay returns same membership" "$MEM_ID" "$(echo "$BODY" | jget '["membershipId"]')"

step "4. Benefits at SILVER"
req GET "$BASE/memberships/$MEM_ID/benefits"
contains "$BODY" FREE_DELIVERY "SILVER benefits include FREE_DELIVERY"
contains "$BODY" '"amount":5' "SILVER discount config amount 5"

step "5. Place orders 1..5 (each within the 30s order window)"
for n in 1 2 3 4 5; do
  req POST "$BASE/orders" -H 'Content-Type: application/json' -H "Idempotency-Key: demo-order-$n" \
    -d "{\"userId\":$USER_ID,\"totalAmount\":100}"
  echo "  order $n -> tierAfter=$(echo "$BODY" | jget '["tierAfter"]')"
done
req GET "$BASE/users/$USER_ID/membership"
check "membership upgraded to PLATINUM" PLATINUM "$(echo "$BODY" | jget '["tier"]')"
check "still ACTIVE" ACTIVE "$(echo "$BODY" | jget '["status"]')"

step "6. Tier evaluation"
req POST "$BASE/users/$USER_ID/tier/evaluate"
check "computedTier PLATINUM" PLATINUM "$(echo "$BODY" | jget '["computedTier"]')"

step "7. Benefits at PLATINUM"
req GET "$BASE/memberships/$MEM_ID/benefits"
contains "$BODY" '"amount":15' "PLATINUM discount config amount 15"
contains "$BODY" PRIORITY_SUPPORT "PLATINUM benefits include PRIORITY_SUPPORT"
contains "$BODY" EXCLUSIVE_DEALS "PLATINUM benefits include EXCLUSIVE_DEALS"
contains "$BODY" '"dealCount":5' "PLATINUM deals config dealCount 5"

echo
echo "Waiting 45s for the 30s order-window to roll off and the scheduler to downgrade..."
sleep 45

step "8. After the order window rolls off -> downgrade to SILVER"
req GET "$BASE/users/$USER_ID/membership"
check "downgraded to SILVER" SILVER "$(echo "$BODY" | jget '["tier"]')"
check "still ACTIVE before expiry" ACTIVE "$(echo "$BODY" | jget '["status"]')"
req GET "$BASE/memberships/$MEM_ID/benefits"
contains "$BODY" FREE_DELIVERY "SILVER benefits restored after downgrade"

echo
echo "Waiting ~560s for the 600s membership to expire..."
sleep 560
for _ in 1 2 3 4 5; do
  req GET "$BASE/users/$USER_ID/membership"
  [ "$(echo "$BODY" | jget '["status"]')" = "EXPIRED" ] && break
  sleep 10
done

step "9. After 600s -> membership expires"
req GET "$BASE/users/$USER_ID/membership"
check "membership EXPIRED" EXPIRED "$(echo "$BODY" | jget '["status"]')"

step "10. Benefits after expiry -> 403"
req GET "$BASE/memberships/$MEM_ID/benefits"
check "benefits http 403" 403 "$HTTP_CODE"

echo
if [ "$FAILURES" -eq 0 ]; then
  echo "ALL STEPS PASSED."
else
  echo "$FAILURES STEP(S) FAILED."
fi
