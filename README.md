# Universal SaaS Platform

A meta-platform for rapid SaaS application development, deployment, and management. Build fully customizable, multi-tenant business applications without writing schema migrations — define entities, fields, relationships, and workflows entirely through APIs.

## Tech Stack

| Layer | Technology |
|-------|-----------|
| **Backend** | Java 17, Spring Boot 3.3.7, Spring Security, Spring Data JPA |
| **Frontend** | React 18, TypeScript 5.5, Material-UI 5, Redux Toolkit, Vite 5 |
| **Database** | PostgreSQL 16 (EAV schema), Flyway migrations |
| **Cache** | Redis 7 (distributed), Caffeine (local fallback) |
| **Messaging** | Apache Kafka 3.8 (KRaft mode), transactional outbox pattern |
| **Auth** | JWT (JJWT), OAuth 2.0, SAML 2.0, LDAP, MFA (TOTP), API Keys |
| **APIs** | REST, GraphQL, OQL (custom query language), WebSocket |
| **Cloud** | AWS (S3, SQS), GCP (Cloud Storage, Pub/Sub), Azure (Blob, Event Hubs) |
| **Build** | Maven (multi-module), npm |
| **Infra** | Podman/Docker Compose |

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                   platform-api                       │
│          REST Controllers, GraphQL, WebSocket        │
├─────────────────────────────────────────────────────┤
│                  platform-service                    │
│              Business Logic, Kafka Events            │
├───────────────┬──────────────┬───────────────────────┤
│  platform-    │  platform-   │  platform-            │
│  repository   │  security    │  dbfirewall           │
│  Data Access  │  JWT, RBAC   │  Query Guard, Cache   │
├───────────────┴──────────────┴───────────────────────┤
│                  platform-model                      │
│            JPA Entities, DTOs, MapStruct              │
├─────────────────────────────────────────────────────┤
│                  platform-common                     │
│          Utilities, Exceptions, Constants            │
└─────────────────────────────────────────────────────┘
```

7 Maven modules with strict layered dependencies. Tenant isolation enforced at every layer via `TenantContext` (ThreadLocal).

## Project Structure

```
platform/
├── server/
│   ├── platform-common/        # Shared utilities, response wrappers, exceptions
│   ├── platform-model/         # JPA entities, DTOs, enums, MapStruct mappers
│   ├── platform-repository/    # Spring Data JPA repositories, specifications
│   ├── platform-security/      # Spring Security, JWT, RBAC, rate limiting
│   ├── platform-dbfirewall/    # Query validation, slow-query audit, tenant isolation
│   ├── platform-service/       # Business logic, Kafka producers, cloud SDKs
│   └── platform-api/           # REST controllers, GraphQL, WebSocket endpoints
├── client/                     # React/TypeScript SPA
│   └── src/
│       ├── pages/              # Page components
│       ├── components/         # Reusable UI components
│       ├── services/           # Axios API clients
│       ├── store/              # Redux slices and thunks
│       ├── hooks/              # Custom React hooks
│       └── types/              # TypeScript definitions
├── database/
│   └── migration/              # Flyway SQL migrations (V1–V30)
└── infrastructure/
    ├── podman-compose.yaml     # PostgreSQL, Redis, Kafka
    ├── aws/                    # CloudFormation templates
    ├── gcp/                    # GCP deployment configs
    └── azure/                  # ARM templates
```

## Prerequisites

- **Java** 17+
- **Maven** 3.8+
- **Node.js** 18+ and npm
- **Podman** or **Docker** (with Compose)

## Quick Start

### 1. Start Infrastructure

```bash
cd infrastructure
podman-compose up -d    # or: docker compose up -d
```

This starts PostgreSQL 16, Redis 7, and Kafka 3.8.

### 2. Build & Run the Backend

```bash
cd server
mvn clean install
mvn spring-boot:run -pl platform-api -Dspring-boot.run.profiles=local
```

Flyway auto-runs all migrations on startup. The API is available at `http://localhost:8080`.

### 3. Start the Frontend

```bash
cd client
npm install
npm run dev
```

The UI is available at `http://localhost:5173` (Vite proxies `/api` requests to port 8080).

### 4. Verify

- **Health check:** `GET http://localhost:8080/actuator/health`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI spec:** `http://localhost:8080/api-docs`

## Key Features

### Dynamic Schema (No-Code Data Modeling)
Create entities and fields at runtime via API. Data is stored using an EAV (Entity-Attribute-Value) pattern with 100 text + 100 bigint physical columns per entity, mapped dynamically to named fields.

**25 field types:** TEXT, NUMBER, EMAIL, PHONE, DATE, DATETIME, PICKLIST, MULTI_PICKLIST, LOOKUP, CHECKBOX, URL, TEXTAREA, RATING, CURRENCY, PERCENT, DECIMAL, AUTO_NUMBER, FORMULA, ROLLUP_SUMMARY, and more.

### Multi-Tenant Architecture
- Row-level tenant isolation on every query
- Soft deletes (`status != 'DELETED'`)
- Configurable per-tenant security policies

### Authentication & Security
- **JWT** with 15-min access tokens and 7-day refresh tokens
- **MFA** via TOTP (authenticator apps)
- **OAuth 2.0** (Google, Microsoft, GitHub)
- **SAML 2.0** for enterprise SSO
- **LDAP** directory integration
- **API Keys** with SHA-256 hashing
- Field-level and record-level access control
- IP whitelist/blacklist per tenant
- Brute-force detection and rate limiting

### Views & Data Presentation
8 view types: **Grid**, **Kanban**, **Calendar**, **Timeline**, **Gallery**, **Chart**, **List**, **Split** — each with type-specific configuration (group-by field, date fields, chart type, etc.).

### Search
PostgreSQL TSVECTOR full-text search with global and entity-scoped queries, prefix matching, and cached results.

### Relationships
One-to-many and many-to-many lookups with nested resolution. Configurable deletion modes (restrict, cascade, set null).

### Event-Driven Architecture
Transactional outbox pattern publishing to 5 Kafka topics (`record`, `entity`, `auth`, `system`, `dlq`). Supports workflow triggers, automation rules, and webhook delivery with exponential backoff retry.

### Workflow Engine
Trigger-based automation (on record create/update/delete, field change, scheduled). Multi-stage approval workflows with conditional transitions.

### Analytics & Reporting
Native SQL aggregations (COUNT, SUM, AVG, MAX, MIN, GROUP BY) with security-scoped results. Dashboard and report definitions stored as JSON configuration.

### Document Management
File upload with SHA-256 checksums, version control, template variable substitution (`{{fieldName}}`), and sequential e-signature workflows.

### Forms & Public Access
Build forms tied to entities. Publish forms with a public slug URL — no authentication required for submissions.

### GraphQL & OQL
- **GraphQL:** Dynamic schema generated from entity/field metadata, custom JSON scalar for dynamic fields
- **OQL:** `SELECT name, email FROM Contacts WHERE status = 'Active'` — a custom query language parsed to secure filter operations

### Multi-Cloud Infrastructure
Swappable backends via factory pattern:
- **Storage:** Local filesystem, AWS S3, GCP Cloud Storage, Azure Blob
- **Messaging:** Kafka, AWS SQS/SNS, GCP Pub/Sub, Azure Event Hubs
- **Caching:** Redis, Caffeine, AWS ElastiCache, GCP Memorystore

### Enterprise
License enforcement, customer/partner portals, sandbox environments, organization hierarchy.

## API Overview

| Domain | Endpoints | Base Path |
|--------|-----------|-----------|
| Auth (login, register, MFA) | 10+ | `/api/v1/auth` |
| Meta Entities | CRUD | `/api/v1/meta/entities` |
| Meta Fields | CRUD | `/api/v1/meta/entities/{id}/fields` |
| Records (dynamic) | CRUD | `/api/v1/records/{entityId}` |
| Views & Filters | CRUD | `/api/v1/meta/views` |
| Search | 3 | `/api/v1/search` |
| Analytics | 6+ | `/api/v1/analytics` |
| Documents | 8+ | `/api/v1/documents` |
| Forms | CRUD | `/api/v1/meta/forms` |
| Public Forms | 2 | `/api/v1/public/forms/{slug}` |
| Webhooks | CRUD | `/api/v1/webhooks` |
| GraphQL | 1 | `/api/v1/graphql` |
| OQL | 1 | `/api/v1/oql` |
| Users, Roles, Permissions | CRUD | `/api/v1/acl/*` |
| Infrastructure Config | CRUD | `/api/v1/admin/infrastructure` |

Full API documentation available via Swagger UI at `/swagger-ui.html`.

## Database Migrations

30 Flyway migrations (V1–V30) covering:

| Versions | Scope |
|----------|-------|
| V1–V3 | Meta tables, data tables (EAV), auxiliary tables |
| V4–V7 | Access control, indexes, seed data, field permissions |
| V8–V13 | Security policies, API keys, OAuth, SAML/LDAP, invitations, organizations |
| V14–V15 | Event system (transactional outbox), workflow engine |
| V16–V18 | Analytics/dashboards, forms/surveys, document management |
| V19–V22 | Enterprise features, webhooks, multi-cloud infra, notifications |
| V23–V27 | Schema refinements, refresh tokens, audit/compliance, org hierarchy |
| V28–V30 | Production indexes, sequences, ANALYZE |

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_NAME` | `platform_db` | Database name |
| `DB_USERNAME` | `platform` | Database user |
| `DB_PASSWORD` | `platform_secret` | Database password |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9094` | Kafka brokers |
| `JWT_SECRET` | (built-in) | JWT signing key |
| `JWT_EXPIRATION_MS` | `900000` | Access token TTL (15 min) |
| `SERVER_PORT` | `8080` | API server port |
| `STORAGE_PATH` | `./uploads` | File storage directory |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Allowed CORS origins |

## Monitoring

| Endpoint | Purpose |
|----------|---------|
| `/actuator/health` | Liveness and readiness |
| `/actuator/metrics` | JVM, HTTP, and custom metrics |
| `/actuator/prometheus` | Prometheus-compatible scrape target |

Structured JSON logging via Logstash encoder. Slow-query audit logs queries exceeding 500ms.

## Building for Production

```bash
# Backend
cd server
mvn clean package -DskipTests
java -jar platform-api/target/platform-api-1.0.0-SNAPSHOT.jar

# Frontend
cd client
npm run build
# Serve dist/ via Nginx or CDN
```

## Troubleshooting

| Issue | Solution |
|-------|----------|
| Port 8080 already in use | `lsof -ti :8080 \| xargs kill -9` |
| Flyway migration fails | Verify PostgreSQL is running and `DB_*` env vars are correct |
| Frontend can't reach API | Check Vite proxy config in `vite.config.ts` |
| Kafka connection refused | Ensure Kafka container is up; external listener is on port `9094` |
| Redis connection failed | Verify Redis container: `podman exec platform-redis redis-cli ping` |

## License

Proprietary. All rights reserved.
