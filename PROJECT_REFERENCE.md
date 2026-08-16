# FirstClub — Project Reference

A single document that describes the **database schema** and the **REST APIs** of the FirstClub tiered-membership demo, so any team member can understand the project.

- For the **step-by-step command-line walkthrough** with real requests/responses → [`test.md`](test.md)
- For the **Postman walkthrough** → [`testPostman.md`](testPostman.md)
- For the **automated end-to-end script** → [`scripts/e2e-demo.sh`](scripts/e2e-demo.sh)

---

## 1. Project Overview

FirstClub is a tiered membership platform demo. A user subscribes to a plan, starts at a base tier (SILVER), and is **automatically upgraded** when their order activity meets tier criteria (e.g. 3+ orders in a 30s window → GOLD, 5+ → PLATINUM). A background scheduler **downgrades** tiers when activity drops off and **expires** memberships when their duration ends. Each tier of a plan grants **benefits** (discounts, free delivery, exclusive deals, priority support).

**Stack:** Java 26 · Maven · H2 (file-based, embedded) · `com.sun.net.httpserver.HttpServer` (no Spring) · Jackson · raw JDBC.

**How to run:**
```bash
mvn -q -B package -DskipTests          # build shaded jar
java -jar target/FirstClub-1.0-SNAPSHOT.jar   # start (API :8080, H2 console :8082)
```

- DB file: `./data/firstclub.mv.db` (H2). Seed runs **only on first boot**; to reseed after changing `data.sql`: stop the server, `rm -rf data`, restart.
- Env overrides: `PORT` (API), `H2_CONSOLE_PORT`, `SCHEDULER_INTERVAL_SECONDS` (default 10), `JDBC_URL`.
- Concurrency: row locks (`SELECT ... FOR UPDATE`), optimistic versioning, unique idempotency keys.
- Scheduler runs every 10s: tier maintenance (up/down-grade) + membership expiry.

---

## 2. Database Schema (8 tables)

> Notes: `"window"` is quoted because `WINDOW` is a reserved word in H2. The `config` column stores a JSON document (H2 `JSON` type). `active_user` is a generated column used to enforce "one ACTIVE membership per user".

### 2.1 `users`
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| name | VARCHAR(100) | NOT NULL |
| email | VARCHAR(255) | NOT NULL, **UNIQUE** |
| cohort | VARCHAR(50) | nullable (e.g. `VIP` used by tier criteria) |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 2.2 `membership_plan`
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| code | VARCHAR(30) | NOT NULL, **UNIQUE** (e.g. `TEST_YEARLY`) |
| description | VARCHAR(100) | nullable |
| price | DECIMAL(10,2) | NOT NULL |
| duration | INT | NOT NULL (number of units) |
| duration_unit | VARCHAR(10) | NOT NULL, DEFAULT `DAYS` (`DAYS` or `SECONDS`) |
| active | BOOLEAN | DEFAULT TRUE |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 2.3 `membership_tier`
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| code | VARCHAR(30) | NOT NULL, **UNIQUE** (SILVER / GOLD / PLATINUM) |
| description | VARCHAR(100) | nullable |
| level | INT | NOT NULL (1 = base, higher = better) |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 2.4 `benefit`
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| code | VARCHAR(50) | NOT NULL, **UNIQUE** (FREE_DELIVERY, DISCOUNT, EXCLUSIVE_DEALS, PRIORITY_SUPPORT) |
| description | VARCHAR(100) | nullable |

### 2.5 `plan_tier_benefit` — which benefits a plan+tier grants
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| plan_id | BIGINT | NOT NULL, **FK → membership_plan(id)** |
| tier_id | BIGINT | NOT NULL, **FK → membership_tier(id)** |
| benefit_id | BIGINT | NOT NULL, **FK → benefit(id)** |
| config | JSON | NOT NULL, DEFAULT `'{}'` — the benefit *rule* (e.g. `{"type":"PERCENT","amount":15}`) |
| — | — | UNIQUE (plan_id, tier_id, benefit_id) |

### 2.6 `tier_criteria` — when a tier is earned
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| tier_id | BIGINT | NOT NULL, **FK → membership_tier(id)** |
| criteria_type | VARCHAR(50) | NOT NULL (`ORDER_COUNT`, `TOTAL_ORDER_VALUE_MONTHLY`, `COHORT`) |
| threshold_value | DECIMAL(20,2) | nullable (count / amount threshold) |
| threshold_text | VARCHAR(100) | nullable (e.g. `VIP` for COHORT) |
| "window" | INT | nullable (rolling window, seconds/days) |
| window_unit | VARCHAR(10) | nullable (`SECONDS` / `DAYS`) |

**Matching rule:** a tier is earned if **ANY** of its criteria is satisfied. `ORDER_COUNT`/`TOTAL_ORDER_VALUE_MONTHLY` are evaluated inside the rolling window; `COHORT` matches the user's cohort text.

### 2.7 `memberships` — a user's subscription
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| user_id | BIGINT | NOT NULL, **FK → users(id)** |
| plan_id | BIGINT | NOT NULL, **FK → membership_plan(id)** |
| tier_id | BIGINT | NOT NULL, **FK → membership_tier(id)** |
| status | VARCHAR(20) | NOT NULL (`ACTIVE`, `CANCELLED`, `EXPIRED`) |
| active_user | BIGINT | GENERATED ALWAYS AS (CASE WHEN status='ACTIVE' THEN user_id END) |
| start_date | TIMESTAMP | NOT NULL |
| end_date | TIMESTAMP | NOT NULL |
| idempotency_key | VARCHAR(64) | nullable, **UNIQUE** |
| version | BIGINT | DEFAULT 0 (optimistic lock) |
| created_at / updated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

- **UNIQUE INDEX `uq_memberships_active_user` ON (active_user)** → enforces *one active membership per user* at the DB level (the generated column is NULL when not ACTIVE, so it never blocks expired/cancelled rows).

### 2.8 `orders`
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| user_id | BIGINT | NOT NULL, **FK → users(id)** |
| total_amount | DECIMAL(10,2) | NOT NULL |
| status | VARCHAR(20) | NOT NULL (`PLACED`) |
| idempotency_key | VARCHAR(64) | nullable, **UNIQUE** |
| order_date | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

- **INDEX `idx_orders_user_date` ON (user_id, order_date)** — speeds up tier evaluation per user.

---

## 3. Seed Data (data.sql)

**Plans** (id, code, price, duration):
| id | code | description | price | duration | unit |
|----|------|-------------|-------|----------|------|
| 1 | TEST_MONTHLY | Demo: 15s membership | 10.00 | 15 | SECONDS |
| 2 | TEST_QUARTERLY | Demo: 45s membership | 25.00 | 45 | SECONDS |
| 3 | MONTHLY | Standard monthly | 199.00 | 30 | DAYS |
| 4 | QUARTERLY | Standard quarterly | 549.00 | 90 | DAYS |
| 5 | YEARLY | Standard yearly | 1999.00 | 365 | DAYS |
| 6 | TEST_YEARLY | Demo: 600s membership | 50.00 | 600 | SECONDS |

**Tiers:** SILVER (level 1), GOLD (level 2), PLATINUM (level 3).

**Benefits:** FREE_DELIVERY, DISCOUNT, EXCLUSIVE_DEALS, PRIORITY_SUPPORT.

**Tier criteria (demo):**
| tier | criteria_type | threshold | window |
|------|---------------|-----------|--------|
| GOLD | ORDER_COUNT | 3 | 30s |
| GOLD | TOTAL_ORDER_VALUE_MONTHLY | 5000 | 30s |
| GOLD | COHORT | `VIP` | — |
| PLATINUM | ORDER_COUNT | 5 | 30s |
| PLATINUM | TOTAL_ORDER_VALUE_MONTHLY | 10000 | 30s |

**Plan → tier → benefit config (plan 6 = TEST_YEARLY, used by the demo):**
- SILVER: FREE_DELIVERY `{FREE_ABOVE, 100}`, DISCOUNT 5%
- GOLD: DISCOUNT 10%, EXCLUSIVE_DEALS `{DEAL_BUNDLE, 3, 600s}`
- PLATINUM: DISCOUNT 15%, EXCLUSIVE_DEALS `{DEAL_BUNDLE, 5, 600s}`, PRIORITY_SUPPORT `{FLAG, true}`

All explicit seed IDs use `RESTART WITH 100` so application-created rows start at 100+.

---

## 4. REST APIs

Base URL: `http://localhost:8080/api/v1` · Content-Type: `application/json` on all requests.

**Conventions:**
- Errors: `{"error": "<message>", "status": <http>}`
- `400` validation / bad request · `404` not found · `409` conflict · `403` forbidden · `201` created · `200` ok
- **Idempotency-Key** header is **required** on `POST /users`-adjacent state-changing calls → specifically `POST /memberships` and `POST /orders`. Same key + same payload returns the same stored result (no duplicate). Missing key → `400`. Max 64 chars.
- Dates are ISO-8601 strings.

### 4.1 Users

**POST `/users`** — create a user.
```json
{ "name": "Demo User", "email": "demo@test.com", "cohort": "VIP" }   // cohort optional
```
→ `201` `{"id":5,"name":"...","email":"...","cohort":null,"createdAt":"..."}` · `409` if email already registered · `400` invalid.

**GET `/users/{userId}`** — get a user. → `200` user object · `404` unknown user.

**GET `/users/{userId}/membership`** — current membership of a user. → `200` membership DTO · `404` no membership yet.

**POST `/users/{userId}/tier/evaluate`** — compute the user's highest eligible tier right now.
→ `200` `{"userId":5,"computedTier":"PLATINUM","previousTier":"PLATINUM","reason":"Reached PLATINUM via: ORDER_COUNT","membershipUpdated":false}` · `409` user has no active membership.

### 4.2 Plans

**GET `/plans`** — list all active plans with per-tier benefits.
→ `200` `[ { "id":6, "code":"TEST_YEARLY", "price":50.00, "duration":600, "durationUnit":"SECONDS", "tierBenefits":[ { "tier":"SILVER", "benefits":[ {"code":"FREE_DELIVERY","description":"...","value":{...}} ] } ] } ]`

**GET `/plans/{planId}`** — single plan with tier benefits. → `200` · `404` unknown/inactive plan.

**GET `/tiers`** — list all tiers (with criteria). → `200`.

### 4.3 Memberships

**POST `/memberships`** — subscribe a user to a plan. Header `Idempotency-Key` required.
```json
{ "userId": 5, "planId": 6, "tierId": null }   // tierId optional; omitted = start at highest eligible tier
```
→ `201` `{"membershipId":2,"userId":5,"plan":"TEST_YEARLY","tier":"SILVER","status":"ACTIVE","startDate":"...","endDate":"...","price":50.00}` (endDate = startDate + plan duration)
- `409` user already has an ACTIVE membership
- `400` missing/invalid key or tier not eligible
- `404` unknown user / plan / tier
- Replaying the same key returns the original membership (idempotent).

**PATCH `/memberships/{membershipId}/tier`** — change a membership's tier.
```json
{ "tierId": 3 }
```
→ `200` updated membership · `403` membership not ACTIVE · `400` target tier not eligible (upgrades only) · `404` unknown membership/tier.

**POST `/memberships/{membershipId}/cancel`** — cancel a membership. Idempotent (re-cancel returns the same CANCELLED membership). → `200` · `403` not ACTIVE.

**GET `/memberships/{membershipId}/benefits`** — benefits of the membership's current tier.
→ `200` `[ {"code":"DISCOUNT","description":"Percent discount","value":{"type":"PERCENT","amount":15}}, ... ]`
· `403` membership not ACTIVE (e.g. EXPIRED/CANCELLED) · `404` unknown membership.

### 4.4 Orders

**POST `/orders`** — place an order. Header `Idempotency-Key` required. Triggers **instant tier upgrade** when criteria are met.
```json
{ "userId": 5, "totalAmount": 100 }
```
→ `201` `{"id":10,"userId":5,"totalAmount":100.00,"status":"PLACED","orderDate":"...","tierAfter":"PLATINUM"}`
· `tierAfter` = the tier the user lands on after this order · `400` missing key · `404` unknown user.

---

## 5. Demo Flow (quick reference)

With the `TEST_YEARLY` (600s) plan — full details in `test.md` / `testPostman.md`:

1. `POST /users` → capture `id`
2. `POST /memberships` (planId 6) → SILVER/ACTIVE, valid 600s
3. `POST /orders` ×3 → 3rd order `tierAfter: GOLD` (instant upgrade)
4. `POST /orders` ×2 more → 5th order `tierAfter: PLATINUM`
5. `GET /users/{id}/membership` → PLATINUM; benefits show PLATINUM rules
6. Wait ~40s (30s order window rolls) → scheduler downgrades to SILVER
7. Wait until 600s total → scheduler expires the membership
8. `GET /memberships/{id}/benefits` → `403`
