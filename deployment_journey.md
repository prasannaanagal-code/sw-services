# 🚀 SW-Services Deployment Journey Log

> **Purpose:** Running record of every step taken to deploy SW-Services microservice using Docker.
> **INSTRUCTION TO AI:** Update this file every time you make a change, fix, or hit an error.

---

## 📖 What is SW-Services?

**SW-Services** = **Sewerage Water Services** — a Java Spring Boot microservice from the **DIGIT Open Source** platform used by Indian municipal governments.

### What it does:
- Manages **sewerage (drainage) connections** for citizens
- Citizens can **apply** for new sewerage connections
- Officers can **approve, reject, or update** applications via workflow
- Sends **SMS/email notifications** on status changes

### Key APIs (`/sw-services/swc/`):
| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST | `_create` | Apply for new sewerage connection |
| POST | `_search` | Search existing connections |
| POST | `_update` | Approve/update/activate connection |

### Technology Stack:
- **Java 17** (upgraded from Java 8 for dependency compatibility)
- **Spring Boot 2.2.6**
- **PostgreSQL** (schema via Flyway migrations)
- **Apache Kafka** (async notifications)
- External DIGIT APIs at `https://dev.digit.org/`

---

## 🗓️ Deployment Journey

### Step 1 — Code Exploration (April 17, 2026)
- Read entire project: `pom.xml`, `Dockerfile`, `docker-compose.yml`, `.env`, `application.properties`
- Identified 3 containers needed: PostgreSQL, Kafka+Zookeeper, sw-service
- Service port: **8091**. Health endpoint: `/sw-services/actuator/health`

---

### Step 2 — First Attempt (April 17, 2026)
- Ran `docker compose up --build`
- **Error:** `MultiStateInstanceUtil.class not found`
- **Root Cause:** `services-common:1.1.0-SNAPSHOT` too old for `enc-client:2.0.4-SNAPSHOT`

---

### Step 3 — Dependency Version Fix
- Upgraded `services-common` → `2.9.0-SNAPSHOT` in `pom.xml`
- **Error:** `class file has wrong version 61.0, should be 52.0`
- **Root Cause:** `services-common:2.9.0` compiled with Java 17, Dockerfile used Java 8

---

### Step 4 — Java Version Upgrade
- Upgraded Dockerfile builder: `maven:3.9.6-eclipse-temurin-17`
- Upgraded Dockerfile runner: `eclipse-temurin:17-jre-alpine`
- Updated `pom.xml` compiler target: Java 11
- **Error:** `EncryptionConfiguration` calls MDMS at startup (requires cloud connectivity)

---

### Step 5 — Root Fix: Remove enc-client Entirely (April 17, 2026)
**Strategy:** Instead of fighting the enc-client bean chain, remove the dependency and provide local stubs.

**Changes made:**
1. Removed `enc-client` from `pom.xml`
2. Created `src/main/java/org/egov/encryption/EncryptionService.java` — local stub interface
3. Created `src/main/java/org/egov/encryption/audit/AuditService.java` — local no-op @Service
4. Created `NoOpEncryptionConfig.java` — provides EncryptionService bean implementation
5. Added `org.egov.encryption` to `@SpringBootApplication(scanBasePackages)` in `SwServiceApplication.java`

---

### Step 6 — SQL Migration Fixes (April 17, 2026)
Found two bugs in DIGIT's upstream migration scripts:
1. **Typo fix:** `V202006020600__sw_create_ddl.sql` line 54: `eg_ws_service` → `eg_sw_service`
2. **Cross-service fix:** `V202205020600__sw_property_data_clean.sql` references `eg_pt_property` (Property Tax table not deployed here) — replaced with `SELECT 1` no-op

---

### ✅ Step 7 — SUCCESS! Service Running (April 17, 2026)

**All 4 containers running:**
```
sw-postgres    Up (healthy)   Port 5432
sw-zookeeper   Up             Port 2181
sw-kafka       Up (healthy)   Port 9092
sw-service     Up (healthy)   Port 8091
```

**Health Check:** `GET http://localhost:8091/sw-services/actuator/health`
```json
{"status":"UP"}
```

**API Test:** `POST http://localhost:8091/sw-services/swc/_search`
→ Returns valid DIGIT JSON response (connection to service confirmed ✅)

---

## 📋 Architecture (How it Works)

```
┌─────────────────────────────────────────────────────────┐
│                    Docker Network: sw-network            │
│                                                         │
│  ┌──────────────┐   ┌──────────────┐   ┌────────────┐  │
│  │  sw-postgres │   │  sw-zookeeper│   │  sw-kafka  │  │
│  │  Port: 5432  │   │  Port: 2181  │   │ Port: 9092 │  │
│  └──────┬───────┘   └──────┬───────┘   └─────┬──────┘  │
│         │                  └────────────────  │          │
│  ┌──────▼──────────────────────────────────── ▼──────┐  │
│  │                   sw-service                       │  │
│  │             Port: 8091 (exposed to host)           │  │
│  │       Spring Boot 2.2.6 | Java 17                 │  │
│  └────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────┘
              ▼ (External calls)
      https://dev.digit.org/
   (MDMS, IDGen, Workflow, etc.)
```

---

## 🔗 Live Endpoints

| Endpoint | URL |
|----------|-----|
| ✅ Health | `GET http://localhost:8091/sw-services/actuator/health` |
| 📋 Search | `POST http://localhost:8091/sw-services/swc/_search` |
| ➕ Create | `POST http://localhost:8091/sw-services/swc/_create` |
| ✏️ Update | `POST http://localhost:8091/sw-services/swc/_update` |

---

## 🔑 Key Fixes Made (For PPT)

| # | Problem | Fix |
|---|---------|-----|
| 1 | Missing `MultiStateInstanceUtil` class | Upgraded `services-common` 1.1.0 → 2.9.0 |
| 2 | Java class version mismatch (52 vs 61) | Upgraded Docker builder/runner to Java 17 |
| 3 | `enc-client` calls MDMS cloud at startup | Removed dep, created local stub classes |
| 4 | SQL typo: `eg_ws_service` vs `eg_sw_service` | Fixed typo in migration script |
| 5 | Cross-service FK: `eg_pt_property` missing | Made migration a no-op `SELECT 1` |

---

## 📌 PPT Key Points

1. **DIGIT Platform** — Digital Infrastructure for Governance used by 2000+ Indian municipal bodies
2. **SW-Services** — Manages sewerage connection lifecycle (apply → verify → approve → activate)
3. **Docker Deployment** — No Java/Maven needed on host; fully containerized
4. **Dependency Debugging** — Resolved Java version chain (Java 8 → 17) and enc-client cloud dependency
5. **Microservice Architecture** — 4 containers working together via Docker network
