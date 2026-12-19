# Nexus Voice architecture

Nexus Voice separates user-facing delivery, business rules, persistence, and model inference into independently deployable services.

```mermaid
flowchart LR
    U[Browser] -->|HTTPS| N[Nginx + React]
    N -->|JSON + bearer token| B[Spring Boot API]
    B -->|JPA| P[(PostgreSQL)]
    B -->|internal HTTP| A[FastAPI inference service]
    A --> L[Groq / Gemini / Ollama]
    B -->|SMTP TLS| G[Gmail]
```

## Trust boundaries

- The browser calls only the Spring Boot API. The inference service is not a public client dependency.
- Spring Security validates signed sessions before protected routes execute.
- `/analytics/**` and `/admin/**` require `ADMIN` or constrained `DEMO` access.
- Registration accepts request DTOs rather than persistence entities. Passwords are BCrypt hashes and are excluded from JSON.
- Verification tokens are random, stored only as SHA-256 hashes, expire after 24 hours, and can be used once.
- Allowed browser origins are configured explicitly through `CORS_ALLOWED_ORIGINS`.

## Authentication flows

### Verified account

```mermaid
sequenceDiagram
    participant UI as React
    participant API as Spring Boot
    participant DB as PostgreSQL
    participant Mail as Gmail SMTP
    UI->>API: POST /user/register
    API->>DB: Save unverified user + BCrypt password
    API->>DB: Save verification-token hash + expiry
    API->>Mail: Send verification link
    UI->>API: GET /auth/verify-email?token=...
    API->>DB: Mark token used and email verified
    UI->>API: POST /auth/login
    API-->>UI: Signed access token + safe profile
```

### Demo workspace

`POST /auth/demo` returns a short-lived session for a dedicated `DEMO` principal. The visitor does not provide a name, email, password, or create a personal account. The role can explore protected product capabilities without inheriting production administrator identity.

## Review processing

```mermaid
sequenceDiagram
    participant UI as React
    participant API as Spring Boot
    participant AI as FastAPI
    participant DB as PostgreSQL
    UI->>API: POST /reviews
    API->>AI: POST /analyze (internal network)
    AI-->>API: sentiment, severity, themes, response
    API->>DB: Persist review and normalized attributes
    API-->>UI: Enriched review
```

If inference is temporarily unavailable, the API persists the original feedback with a neutral fallback. A production evolution should move enrichment to a queue/outbox so inference latency and retries do not hold the HTTP request open.

## Configuration

Copy `.env.example` to `.env`. Gmail requires two-step verification and an App Password; the regular Google account password must never be used. When SMTP is intentionally absent in local development, the server logs the verification URL instead of sending mail.

## Remaining production evolution

- Replace `hibernate.ddl-auto=update` with versioned Flyway migrations.
- Move access tokens to secure, HTTP-only, SameSite cookies with refresh-token rotation.
- Add rate limiting and automated cleanup for demo sessions and verification attempts.
- Queue model analysis with an outbox pattern for retries and back-pressure.
- Add contract tests between Spring Boot and FastAPI plus end-to-end auth tests.
- Add observability for model latency, fallback rate, token usage, and mail delivery.
