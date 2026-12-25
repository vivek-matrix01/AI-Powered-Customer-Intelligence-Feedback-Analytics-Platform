# Nexus Voice architecture

Nexus Voice converts feedback into verified complaint features and product analytics. A deterministic Java policy creates support tickets when action is justified.

```mermaid
flowchart LR
    U[Browser] --> N[Nginx + React]
    N -->|JSON + JWT| B[Spring Boot]
    B --> D[(PostgreSQL)]
    D --> W[Review worker]
    W --> G[Instruction screening + PII redaction]
    G --> A[FastAPI classifier]
    A --> L[Groq / Gemini / Ollama]
    A --> V[Schema + evidence validation]
    V --> R[Java business rules]
    R --> D
    R --> T[Support tickets + audit events]
    T --> M[Gmail notifications]
```

## Review submission and triage

`POST /reviews` persists a pending review and returns HTTP 202. A scheduled worker claims pending rows using a database lock and a recoverable lease. The model call runs outside the database transaction. The worker validates fixed feature names, exact states and evidence copied from redacted customer text. Completion persists the analysis and any ticket together.

The classifier supplies sentiment and seven features. Each feature is present, absent or unknown. It has no tools or authority to perform transactions.

| Condition | Deterministic action |
| --- | --- |
| Safety signal | P1, urgent human review |
| Product damage and refund request | P1 |
| Damage, refund, delivery or support issue | P2 |
| Packaging or pricing issue | P3 |
| Suspicious instruction or ambiguous critical feature | Manual review (P2, or P1 for a safety signal) |
| No actionable feature | Analytics only |

Failed model calls retry up to three times. Persistent failures create a human-review ticket and are excluded from sentiment counts. The browser polls review history while processing is pending.

A ticket follows OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED. Each transition creates a ticket event. First response targets default to 60, 240 and 1440 minutes by priority. A scheduled job records an escalation if an OPEN ticket misses its deadline. Real verified customers receive a simple Gmail notification following committed ticket creation and status changes; demo users receive none. Escalation is visible in the support dashboard and audit history. The application does not execute refunds or replacements.

## Access boundaries

- Spring Security authenticates JWTs and enforces role permissions. Tickets and reviews are additionally scoped by owner; administrators can manage real tickets, and demo visitors can manage only their own.
- Each demo session creates a random technical principal and seed data for product 101. Demo analytics and assistant context are scoped to that principal. Old shared demo tokens are rejected.
- Login, registration, demo creation, reviews and assistant calls have single-instance token buckets. Demo AI consumption is also limited per source address.
- The browser's assistant request contains a question and product ID. Spring Boot fetches authorized PostgreSQL aggregates before forwarding; arbitrary client-provided analytics are not trusted.
- Common email, phone and payment-like numbers are redacted before LLM requests. Suspicious instruction patterns are routed for human review. Strict model-output validation, evidence checks and backend policy enforce decision boundaries. Pattern screening and evidence matching alone cannot guarantee protection against adversarial inputs or inaccurate classifications.
- Passwords use BCrypt; verification links have random tokens, hashed storage, expiry and one-time consumption.
- The Python service stays on the Compose network locally and is a private Render service in production. Production requests from Java also carry a shared server-only token. Browser-to-Java traffic uses HTTPS.

## API flow

```mermaid
sequenceDiagram
    participant UI as React
    participant API as Spring Boot
    participant DB as PostgreSQL
    participant AI as FastAPI
    UI->>API: POST /reviews
    API->>DB: Store PENDING
    API-->>UI: 202 Accepted
    API->>DB: Claim job with processing lease
    API->>AI: Redacted complaint
    AI-->>API: Structured features and evidence
    API->>DB: Atomic result + optional ticket + audit event
    UI->>API: GET /reviews/user
    API-->>UI: Completed result and ticket reference
    UI->>API: GET /tickets
    UI->>API: POST /tickets/{id}/transition
    API->>DB: Validate transition and update audit trail
```

## Production evolution

- Production uses Flyway with schema validation. Add an explicit legacy-database migration before reusing a Hibernate-managed database, and add data-retention cleanup for expired demo principals.
- Distribute rate limits via Redis before horizontally scaling the Java service; add durable notification retries and a separate worker pool as volume grows.
- Use HTTP-only authentication cookies with CSRF protection, refresh rotation and revocation.
- Expand adversarial evaluation, source evidence checks, dependency scanning and end-to-end security coverage; monitor queue delay, model failures, SLA breaches and notification delivery.
- Add organization and product ownership for multi-tenant deployment.
