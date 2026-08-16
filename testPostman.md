# FirstClub — Postman End-to-End Test (TEST_YEARLY)

Full membership lifecycle demo using the `TEST_YEARLY` plan (duration **600s**) — **Subscribe → orders upgrade SILVER→GOLD→PLATINUM → automatic downgrade → automatic expiry** — tested step by step in **Postman**.

## Setup

1. Start the server: `java -jar target/FirstClub-1.0-SNAPSHOT.jar` (API on `http://localhost:8080`).
   - If `TEST_YEARLY` is missing from Step 1, stop the server, `rm -rf data`, and restart (seed runs on first boot).
2. Open Postman → **New → Collection** (e.g. `FirstClub`).
3. For the body of each request select **raw** with format **JSON**.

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

> Note: user/membership IDs below (`5`, `2`) are from a sample run. Capture the IDs returned in Steps 2 and 3 and use them in later steps.

## Flow Overview

| # | Method & Endpoint | Body/Header | Expected |
|---|-------------------|-------------|----------|
| 1 | `GET /plans` | — | 200, `TEST_YEARLY` id=6, 600s |
| 2 | `POST /users` | name + email | 201 |
| 3 | `POST /memberships` | userId, planId 6, `Idempotency-Key` | 201, SILVER/ACTIVE |
| 4 | `POST /memberships` (same key) | replay | same membershipId |
| 5 | `GET /memberships/{id}/benefits` | — | 200, SILVER benefits |
| 6 | `POST /orders` ×5 | userId, totalAmount 100, keys | 201, order 3 → GOLD, order 5 → PLATINUM |
| 7 | `GET /users/{id}/membership` | — | 200, PLATINUM |
| 8 | `POST /users/{id}/tier/evaluate` | — | 200, computedTier PLATINUM |
| 9 | `GET /memberships/{id}/benefits` | — | 200, PLATINUM benefits |
| 10 | wait ~45s, then Step 7 & 5 again | — | 200, SILVER (downgrade) |
| 11 | wait until 600s elapsed, then Step 7 | — | 200, EXPIRED |
| 12 | `GET /memberships/{id}/benefits` | — | 403 |

---

## Step 1 — List plans

**Postman:** `GET` → `http://localhost:8080/api/v1/plans`  (no headers, no body)

**Expected:** HTTP `200`

**Response (sample, filtered to TEST_YEARLY):**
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
        { "code": "FREE_DELIVERY", "value": { "type": "FREE_ABOVE", "minOrderAmount": 100 } },
        { "code": "DISCOUNT", "value": { "type": "PERCENT", "amount": 5 } }
      ]
    },
    {
      "tier": "GOLD",
      "benefits": [
        { "code": "DISCOUNT", "value": { "type": "PERCENT", "amount": 10 } },
        { "code": "EXCLUSIVE_DEALS", "value": { "type": "DEAL_BUNDLE", "dealCount": 3, "validSeconds": 600 } }
      ]
    },
    {
      "tier": "PLATINUM",
      "benefits": [
        { "code": "DISCOUNT", "value": { "type": "PERCENT", "amount": 15 } },
        { "code": "EXCLUSIVE_DEALS", "value": { "type": "DEAL_BUNDLE", "dealCount": 5, "validSeconds": 600 } },
        { "code": "PRIORITY_SUPPORT", "value": { "type": "FLAG", "enabled": true } }
      ]
    }
  ]
}
```

**Verify:** plan exists, duration 600s, durationUnit `SECONDS`.

---

## Step 2 — Create user

**Postman:** `POST` → `http://localhost:8080/api/v1/users`

**Headers:** `Content-Type: application/json`

**Body (raw JSON):**
```json
{
  "name": "Demo User",
  "email": "demo@postman-test.com"
}
```

**Expected:** HTTP `201`

**Response (sample):**
```json
{"id":5,"name":"Demo User","email":"demo@postman-test.com","cohort":null,"createdAt":"2026-08-16T23:44:23.471578"}
```

**Verify:** `201`. **Capture `id` → use as `userId` in later steps.**

---

## Step 3 — Subscribe to TEST_YEARLY

**Postman:** `POST` → `http://localhost:8080/api/v1/memberships`

**Headers:**
```
Content-Type: application/json
Idempotency-Key: sub-postman-1
```

**Body (raw JSON):**
```json
{
  "userId": 5,
  "planId": 6
}
```

**Expected:** HTTP `201`

**Response (sample):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"ACTIVE","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** tier `SILVER`, status `ACTIVE`, `endDate - startDate = 600s`. **Capture `membershipId` → use in benefit steps.**

---

## Step 4 — Replay same subscribe call (idempotency)

**Postman:** `POST` → `http://localhost:8080/api/v1/memberships` — **same body, same `Idempotency-Key: sub-postman-1`** as Step 3.

**Expected:** HTTP `201`

**Response:** identical to Step 3 — same `membershipId` (2), no new row.

**Verify:** replay returns the exact same membership; no duplicate subscription created.

---

## Step 5 — Benefits at SILVER

**Postman:** `GET` → `http://localhost:8080/api/v1/memberships/2/benefits`

**Expected:** HTTP `200`

**Response (sample):**
```json
[
  {"code":"FREE_DELIVERY","description":"Free delivery above min order","value":{"type":"FREE_ABOVE","minOrderAmount":100}},
  {"code":"DISCOUNT","description":"Percent discount","value":{"type":"PERCENT","amount":5}}
]
```

**Verify:** FREE_DELIVERY + DISCOUNT `amount:5` (SILVER benefits).

---

## Step 6 — Place orders 1..5 (30s order window)

**Postman:** `POST` → `http://localhost:8080/api/v1/orders` — repeat 5 times.

**Headers:**
```
Content-Type: application/json
Idempotency-Key: order-postman-1   (…-2, …-3, …-4, …-5)
```

**Body (raw JSON):**
```json
{
  "userId": 5,
  "totalAmount": 100
}
```

**Expected:** HTTP `201` for each.

**Responses (sample):**
```json
{"id":6,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.536424","tierAfter":"SILVER"}
{"id":7,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.542416","tierAfter":"SILVER"}
{"id":8,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.548133","tierAfter":"GOLD"}      <- 3rd order
{"id":9,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.554437","tierAfter":"GOLD"}
{"id":10,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"2026-08-16T23:44:23.560478","tierAfter":"PLATINUM"}  <- 5th order
```

**Verify:** `tierAfter` climbs SILVER → GOLD (order 3) → PLATINUM (order 5).

---

## Step 7 — Get membership after 5 orders

**Postman:** `GET` → `http://localhost:8080/api/v1/users/5/membership`

**Expected:** HTTP `200`

**Response (sample):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"PLATINUM","status":"ACTIVE","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** tier `PLATINUM`, still `ACTIVE`.

---

## Step 8 — Evaluate tier

**Postman:** `POST` → `http://localhost:8080/api/v1/users/5/tier/evaluate`

**Expected:** HTTP `200`

**Response (sample):**
```json
{"userId":5,"computedTier":"PLATINUM","previousTier":"PLATINUM","reason":"Reached PLATINUM via: ORDER_COUNT","membershipUpdated":false}
```

**Verify:** `computedTier: PLATINUM`, reason `ORDER_COUNT`.

---

## Step 9 — Benefits at PLATINUM

**Postman:** `GET` → `http://localhost:8080/api/v1/memberships/2/benefits`

**Expected:** HTTP `200`

**Response (sample):**
```json
[
  {"code":"DISCOUNT","description":"Percent discount","value":{"type":"PERCENT","amount":15}},
  {"code":"EXCLUSIVE_DEALS","description":"Access to exclusive deals","value":{"type":"DEAL_BUNDLE","dealCount":5,"validSeconds":600}},
  {"code":"PRIORITY_SUPPORT","description":"Priority customer support","value":{"type":"FLAG","enabled":true}}
]
```

**Verify:** DISCOUNT `amount:15`, EXCLUSIVE_DEALS `dealCount:5`, PRIORITY_SUPPORT.

---

## Step 10 — Wait ~45s → automatic downgrade

Wait **~45 seconds** (the 30s order window rolls off; the scheduler runs every 10s and downgrades).

**Postman:** `GET` → `http://localhost:8080/api/v1/users/5/membership`

**Expected:** HTTP `200`

**Response (sample):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"ACTIVE","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** tier back to `SILVER`, still `ACTIVE`.

Then `GET` → `http://localhost:8080/api/v1/memberships/2/benefits` → HTTP `200` with SILVER benefits (FREE_DELIVERY, DISCOUNT 5) — benefits reverted.

---

## Step 11 — Wait until 600s elapsed → automatic expiry

Wait until the total elapsed time passes **600s** from the subscribe call.

**Postman:** `GET` → `http://localhost:8080/api/v1/users/5/membership`

**Expected:** HTTP `200`

**Response (sample):**
```json
{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"EXPIRED","startDate":"2026-08-16T23:44:23.498571","endDate":"2026-08-16T23:47:23.498571","price":50.00}
```

**Verify:** status `EXPIRED`.

---

## Step 12 — Benefits after expiry (must fail)

**Postman:** `GET` → `http://localhost:8080/api/v1/memberships/2/benefits`

**Expected:** HTTP `403`

**Response (sample):**
```json
{"error":"Membership is not active (status=EXPIRED)","status":403}
```

**Verify:** benefits rejected once the membership is expired.

---

## Optional — also test error cases in Postman

| Scenario | Postman | Expected |
|----------|---------|----------|
| Duplicate user email | `POST /users` with same email again | `409` |
| Order without `Idempotency-Key` | `POST /orders` (no header) | `400` |
| Benefits of a cancelled/expired membership | `GET /memberships/{id}/benefits` | `403` |
| Unknown user | `GET /users/999/membership` | `404` |
| Subscribe while already active | `POST /memberships` (new key) | `409` |

---

## Summary

1. Subscribe → `SILVER/ACTIVE` (600s).
2. 3rd order → instant `GOLD`; 5th order → instant `PLATINUM`.
3. After the 30s order window rolls → scheduled downgrade to `SILVER`.
4. After 600s → scheduled expiry to `EXPIRED`.
5. Benefits follow the tier and are blocked (`403`) once expired.
