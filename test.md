# FirstClub — End-to-End Test (TEST_YEARLY)

Full membership lifecycle demo using the `TEST_YEARLY` plan (duration **600s**), so the whole flow completes in ~10 minutes:

**Subscribe → orders upgrade SILVER→GOLD→PLATINUM → automatic downgrade → automatic expiry.**

## Prerequisites

- Server running: `java -jar target/FirstClub-1.0-SNAPSHOT.jar` (API on `http://localhost:8080`, H2 console on 8082).
- Fresh DB so `TEST_YEARLY` is seeded: `rm -rf data` before first start (seed runs on first boot only).
- Base URL: `http://localhost:8080/api/v1`

### If ports 8080 / 8082 are not free

If the server fails to start with `port already in use` (or the app throws "Database ... already in use"), another instance is still running. Free the ports with:

```bash
# 1. see which process holds the ports
lsof -nP -iTCP:8080 -iTCP:8082 -sTCP:LISTEN

# 2. kill it (graceful SIGTERM releases ports + the DB lock)
lsof -nP -iTCP:8080 -iTCP:8082 -sTCP:LISTEN -t | xargs kill

# 3. verify they are free (should print nothing)
lsof -nP -iTCP:8080 -iTCP:8082 -sTCP:LISTEN
```

> If you started the app from IntelliJ, use its Stop button first; otherwise a background `java -jar` may still hold the ports/DB.

## Flow Overview

| # | Action | Expected |
|---|--------|----------|
| 1 | List plans | `TEST_YEARLY` id=6, duration 600s |
| 2 | Create user | `201` |
| 3 | Subscribe to TEST_YEARLY | `201`, tier SILVER, ACTIVE, endDate = now+600s |
| 4 | Replay same subscribe | same `membershipId` (idempotency) |
| 5 | Benefits at SILVER | FREE_DELIVERY, DISCOUNT 5 |
| 6 | Orders 1..5 | order 3 → GOLD, order 5 → PLATINUM |
| 7 | Get membership | tier PLATINUM |
| 8 | Evaluate tier | computedTier PLATINUM |
| 9 | Benefits at PLATINUM | DISCOUNT 15, EXCLUSIVE_DEALS dealCount 5, PRIORITY_SUPPORT |
| 10 | Wait ~45s | downgrade to SILVER (30s window rolled off) |
| 11 | Wait ~135s more | membership EXPIRED |
| 12 | Benefits after expiry | `403` |

---

## Step 1 — List plans

**Request:**
```bash
curl -s http://localhost:8080/api/v1/plans | python3 -m json.tool   # filter TEST_YEARLY (id=6) shown below
```

**Response (HTTP 200):**
```json
{
  "id": 6,
  "code": "TEST_YEARLY",
  "description": "Demo: 600s membership",
  "price": 50.0,
  "duration": 600,
  "durationUnit": "SECONDS",
  "tierBenefits": [
    {
      "tier": "SILVER",
      "benefits": [
        { "code": "FREE_DELIVERY", "description": "Free delivery above min order", "value": { "type": "FREE_ABOVE", "minOrderAmount": 100 } },
        { "code": "DISCOUNT", "description": "Percent discount", "value": { "type": "PERCENT", "amount": 5 } }
      ]
    },
    {
      "tier": "GOLD",
      "benefits": [
        { "code": "DISCOUNT", "description": "Percent discount", "value": { "type": "PERCENT", "amount": 10 } },
        { "code": "EXCLUSIVE_DEALS", "description": "Access to exclusive deals", "value": { "type": "DEAL_BUNDLE", "dealCount": 3, "validSeconds": 600 } }
      ]
    },
    {
      "tier": "PLATINUM",
      "benefits": [
        { "code": "DISCOUNT", "description": "Percent discount", "value": { "type": "PERCENT", "amount": 15 } },
        { "code": "EXCLUSIVE_DEALS", "description": "Access to exclusive deals", "value": { "type": "DEAL_BUNDLE", "dealCount": 5, "validSeconds": 600 } },
        { "code": "PRIORITY_SUPPORT", "description": "Priority customer support", "value": { "type": "FLAG", "enabled": true } }
      ]
    }
  ]
}
```

**Verify:** plan exists, duration 600s SECONDS.

---

## Step 2 — Create user

**Request:**
```bash
curl -s -X POST http://localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"name":"Demo User","email":"demo1786904063@test.com"}'
```

**Response (HTTP 201):**
```json
{"id":5,"name":"Demo User","email":"demo1786904063@test.com","cohort":null,"createdAt":"2026-08-16T23:44:23.471578"}
```

**Verify:** `201`, capture `userId` (here `5`).

---

## Step 3 — Subscribe to TEST_YEARLY

**Request:**
```bash
curl -s -X POST http://localhost:8080/api/v1/memberships \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: sub-1786904063' \
  -d '{"userId":5,"planId":6}'
```

**Response (HTTP 201):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"ACTIVE","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** tier `SILVER`, status `ACTIVE`, `endDate - startDate = 600s`. Capture `membershipId` (here `2`).

---

## Step 4 — Replay same subscribe call (idempotency)

**Request:** same payload + same `Idempotency-Key` as Step 3.

**Response (HTTP 201):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"ACTIVE","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** same `membershipId` (2) — no duplicate membership created.

---

## Step 5 — Benefits at SILVER

**Request:**
```bash
curl -s http://localhost:8080/api/v1/memberships/2/benefits
```

**Response (HTTP 200):**
```json
[
  {"code":"FREE_DELIVERY","description":"Free delivery above min order","value":{"type":"FREE_ABOVE","minOrderAmount":100}},
  {"code":"DISCOUNT","description":"Percent discount","value":{"type":"PERCENT","amount":5}}
]
```

**Verify:** FREE_DELIVERY + DISCOUNT 5 (SILVER benefits).

---

## Step 6 — Place orders 1..5 (30s order window)

**Request (order 1):**
```bash
curl -s -X POST http://localhost:8080/api/v1/orders \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: ord-1786904063-1' \
  -d '{"userId":5,"totalAmount":100}'
```

**Response order 1 (HTTP 201):**
```json
{"id":6,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.536424","tierAfter":"SILVER"}
```

**Response order 2 (HTTP 201):**
```json
{"id":7,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.542416","tierAfter":"SILVER"}
```

**Response order 3 (HTTP 201):** — instant upgrade to GOLD
```json
{"id":8,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.548133","tierAfter":"GOLD"}
```

**Response order 4 (HTTP 201):**
```json
{"id":9,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.554437","tierAfter":"GOLD"}
```

**Response order 5 (HTTP 201):** — instant upgrade to PLATINUM
```json
{"id":10,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.560478","tierAfter":"PLATINUM"}
```

**Verify:** `tierAfter` climbs SILVER → GOLD (order 3) → PLATINUM (order 5).

---

## Step 7 — Get membership after 5 orders

**Request:**
```bash
curl -s http://localhost:8080/api/v1/users/5/membership
```

**Response (HTTP 200):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"PLATINUM","status":"ACTIVE","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** tier `PLATINUM`, still `ACTIVE`.

---

## Step 8 — Evaluate tier

**Request:**
```bash
curl -s -X POST http://localhost:8080/api/v1/users/5/tier/evaluate
```

**Response (HTTP 200):**
```json
{"userId":5,"computedTier":"PLATINUM","previousTier":"PLATINUM","reason":"Reached PLATINUM via: ORDER_COUNT","membershipUpdated":false}
```

**Verify:** `computedTier: PLATINUM`, reason `ORDER_COUNT` (5 orders in window).

---

## Step 9 — Benefits at PLATINUM

**Request:**
```bash
curl -s http://localhost:8080/api/v1/memberships/2/benefits
```

**Response (HTTP 200):**
```json
[
  {"code":"DISCOUNT","description":"Percent discount","value":{"type":"PERCENT","amount":15}},
  {"code":"EXCLUSIVE_DEALS","description":"Access to exclusive deals","value":{"type":"DEAL_BUNDLE","dealCount":5,"validSeconds":600}},
  {"code":"PRIORITY_SUPPORT","description":"Priority customer support","value":{"type":"FLAG","enabled":true}}
]
```

**Verify:** PLATINUM benefits — DISCOUNT 15, EXCLUSIVE_DEALS (`dealCount:5`), PRIORITY_SUPPORT.

---

## Step 10 — Wait ~45s, then automatic downgrade

Wait for the 30s order-window to roll off; the scheduler (every 10s) downgrades.

**Request:**
```bash
curl -s http://localhost:8080/api/v1/users/5/membership
```

**Response (HTTP 200):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"ACTIVE","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** tier back to `SILVER`, still `ACTIVE` (window rolled, no orders in window).

**Benefits after downgrade (HTTP 200):**
```json
[
  {"code":"FREE_DELIVERY","description":"Free delivery above min order","value":{"type":"FREE_ABOVE","minOrderAmount":100}},
  {"code":"DISCOUNT","description":"Percent discount","value":{"type":"PERCENT","amount":5}}
]
```

**Verify:** benefits reverted to SILVER set.

---

## Step 11 — Wait until 600s elapsed, then automatic expiry

**Request:**
```bash
curl -s http://localhost:8080/api/v1/users/5/membership
```

**Response (HTTP 200):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"EXPIRED","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** status `EXPIRED` — expiry scheduler ran at `endDate`.

---

## Step 12 — Benefits after expiry (must fail)

**Request:**
```bash
curl -s http://localhost:8080/api/v1/memberships/2/benefits
```

**Response (HTTP 403):**
```json
{"error":"Membership is not active (status=EXPIRED)","status":403}
```

**Verify:** benefits rejected once membership is expired.

---

## Summary

The whole lifecycle works end-to-end:

1. Subscribe → `SILVER/ACTIVE` (600s).
2. 3rd order → instant `GOLD`; 5th order → instant `PLATINUM`.
3. After the 30s order window rolls → scheduled downgrade to `SILVER`.
4. After 600s → scheduled expiry to `EXPIRED`.
5. Benefits follow the tier and are blocked (`403`) once expired.
