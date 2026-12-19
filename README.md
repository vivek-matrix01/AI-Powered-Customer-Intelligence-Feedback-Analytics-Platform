# Nexus Voice

Nexus Voice turns unstructured customer reviews into product intelligence. It detects sentiment and severity, extracts recurring themes, drafts a customer-facing response, and aggregates product-level signals for support and product teams.

The public homepage explains that value before asking a visitor to sign in. A one-click demo opens a role-aware workspace without collecting personal information. Standard accounts use BCrypt passwords and must complete a single-use email verification link.

## Stack

- React 19 + Vite for the product experience
- Spring Boot + Spring Security for authentication, authorization, and business APIs
- PostgreSQL for users, reviews, categories, keywords, and verification state
- FastAPI + LangChain for model-provider orchestration
- Gmail SMTP for verification delivery
- Docker Compose for local service orchestration

See [architecture_flowchart.md](./architecture_flowchart.md) for trust boundaries, sequence diagrams, and known production evolutions.

## Run locally

1. Copy `.env.example` to `.env` and replace development values.
2. Configure at least one model provider. Ollama can be used without a hosted API key.
3. For real verification email, set `GMAIL_USERNAME` and a Google App Password in `GMAIL_APP_PASSWORD`.
4. Run `docker compose up --build`.
5. Open `http://localhost:5173`.

For local development without SMTP credentials, the backend logs the verification URL. This fallback must not be used as a production verification channel.

## Main flows

- `POST /auth/demo` — one-click demo session
- `POST /user/register` — create an unverified user and send verification email
- `GET /auth/verify-email?token=...` — consume a single-use verification token
- `POST /auth/login` — authenticate a verified user
- `POST /reviews` — analyze and persist feedback
- `GET /reviews/user` — fetch the signed-in user's history
- `GET /analytics/{productId}` — privileged product analytics
- `POST /admin/chat` — privileged assistant gateway

## Engineering decisions worth discussing

- The Java API is the only public gateway to inference, keeping provider topology and service credentials out of the browser.
- Request DTOs prevent mass assignment into JPA entities.
- Hashed verification tokens protect unused links if the database is exposed.
- The demo is a real authorization role, not hardcoded client data.
- The synchronous inference path keeps the prototype simple, while the architecture document identifies a queue/outbox as the next scale step.
