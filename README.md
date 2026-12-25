# Nexus Voice

Nexus Voice turns unstructured customer feedback into product analytics and actionable support tickets. The AI extracts complaint features and source evidence; a Java rule engine establishes priority and determines whether an issue needs human attention.

## Run locally

1. Copy `.env.example` to the git-ignored `.env` and set PostgreSQL and JWT credentials.
2. Configure an AI provider and optional Gmail App Password.
3. Run `docker compose up --build`.
4. Open http://localhost:5173 and launch the demo. Product 101 includes private synthetic feedback and a support ticket for that session.

Submit a damaged product with a refund request; the review is queued and a P1 support ticket appears after feature extraction. Open Tickets, take ownership, start investigation, add a resolution note and close the ticket. Demo sessions never send real email.

Public registration creates a `USER` account. For a real support workspace, a database operator must explicitly provision an `ADMIN` role for an authorized, verified account. There is no public role-elevation endpoint.

## Deploy on Vercel and Render

Deploy both Render services and the Vercel frontend from the same release branch or commit. The AI contract and queued review response changed together.

| Deployment | Root directory | Environment template |
| --- | --- | --- |
| Vercel, React/Vite | `FrontEnd` | [Vercel frontend](FrontEnd/.env.vercel.example) |
| Render web service, Docker/Java | `Backend/project` | [Render Java API](Backend/project/.env.render.example) |
| Render private service, Docker/Python | `AiCustomerAssitant` | [Render Python AI](AiCustomerAssitant/.env.render.example) |

1. Create or select a **fresh PostgreSQL database** in the Render services' region. Put its internal host, port and database in `SPRING_DATASOURCE_URL=jdbc:postgresql://host:port/database`. Set the username and password separately. The `prod` profile runs Flyway and validates the schema. An existing Hibernate-managed database requires a backup and explicit migration before use. Flyway refuses to adopt a nonempty database without migration history.
2. Deploy the private Python service using its Dockerfile. Set `APP_ENV=production`, `PORT=8000`, a random `AI_SERVICE_TOKEN` of at least 32 bytes, and at least one AI provider. Copy the private `host:port` from Render into Java's `AI_SERVICE_ADDRESS`. Set the same token on both services.
3. Deploy the Java web service using its Dockerfile and `SPRING_PROFILES_ACTIVE=prod`. Set its database credentials and a stable random `JWT_SECRET`. Set `FRONTEND_URL` to the Vercel HTTPS origin and include that exact origin in `CORS_ALLOWED_ORIGINS`. Use `/actuator/health/readiness` as the Render health check.
4. On Vercel, set `VITE_BACKEND_URL` to the public Java HTTPS origin before building. The checked-in Vercel config builds with `npm run build -- --mode vercel` and publishes `dist`. The service-specific example files are copy references for dashboard variables. A push does not upload local ignored environment files.
5. Check readiness, open the Vercel site, create a demo, submit a damaged-product refund complaint, and check the ticket appears after analysis. With real SMTP configured, test signup and delivery using an authorized inbox.

The optional [Render Blueprint](render.yaml) defines the two services with automatic deployment off. Applying it provisions paid Starter services. Create the database separately and enter the dashboard variables during setup. The Java service uses Gmail SMTP on port 587. Render Free web services block that port, so use paid compute for real email delivery. The production demo remains available without mail credentials, while public registration requires working SMTP. [Render outbound port policy](https://render.com/docs/outbound-connections)

Only `VITE_BACKEND_URL` belongs in Vercel. Keep SMTP credentials and the JWT secret on Java, model keys on Python, and the shared service token on both. Keep one Java instance until rate limits have a shared store.

## API endpoints

- `POST /auth/demo`, `POST /user/register`, `GET /auth/verify-email`, `POST /auth/login`, `GET /user/me`
- `POST /reviews` (202 accepted), `GET /reviews/user`, `GET /reviews/{id}`
- `GET /tickets`, `GET /tickets/{id}`, `POST /tickets/{id}/transition`
- `GET /analytics/{productId}`, `POST /admin/chat` (message and optional productId)

The backend uses Spring Boot, Spring Security, PostgreSQL and a durable review queue based on database rows. FastAPI and LangChain provide constrained LLM feature extraction. The React dashboard shows ticket status, priority, response deadlines, evidence and audit history. Gmail delivers account verification and ticket updates for real verified users.

See [architecture_flowchart.md](./architecture_flowchart.md) for the trust boundaries, decision table, processing state and production limitations.

## Local tests

```shell
cd Backend/project
mvn -Dtest=ComplaintRulesTest,RateLimitFilterTest,TicketServiceTest test
```

```shell
cd AiCustomerAssitant
python -m unittest test_classifier
```

```shell
cd FrontEnd
npm run lint
npm run build
```

GitHub Actions runs these targeted tests, frontend build and npm dependency audit on changes.
