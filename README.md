# FirstClub — Tiered Membership Platform

A Java demo of a tiered membership system: users subscribe to a plan, earn tier upgrades (SILVER → GOLD → PLATINUM) based on order activity, and a background scheduler handles automatic downgrades and membership expiry.

**Stack:** Java 26 · Maven · H2 (embedded, file-based) · plain JDBC · `com.sun.net.httpserver.HttpServer` (no framework).

## Run

```bash
mvn -q -B package -DskipTests
java -jar target/FirstClub-1.0-SNAPSHOT.jar
```

- REST API: `http://localhost:8080/api/v1`
- H2 console: `http://localhost:8082` (user `sa`, blank password)
- DB file: `./data/firstclub.mv.db` (seed runs on first boot; delete `data/` to reseed)

## Documentation

| Goal | File |
|------|------|
| **Database schema & REST APIs** (tables, columns, endpoints, payloads) | [PROJECT_REFERENCE.md](PROJECT_REFERENCE.md) |
| **Manual test via curl** (step-by-step with real requests/responses) | [test.md](test.md) |
| **Manual test via Postman** | [testPostman.md](testPostman.md) |
| **Automated end-to-end test** | [scripts/e2e-demo.sh](scripts/e2e-demo.sh) |
