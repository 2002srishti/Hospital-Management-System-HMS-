# Local development stack

This Compose stack is for local development only. It starts the six Spring services, PostgreSQL with pgvector, Kafka topics, and Keycloak. Local default passwords are deliberately simple; replace them before exposing any port outside your development machine.

## Start

1. Install Docker Desktop and start its Linux container engine.
2. Copy `.env.example` to `.env`. Keep `.env` out of source control. The sample credentials are for local development only.
3. Start the stack from the repository root:

   ```powershell
   Copy-Item .env.example .env
   $jdk = (Resolve-Path '.tools\jdk-21.0.13.1+2').Path
   $env:JAVA_HOME = $jdk
   $env:Path = "$jdk\bin;$env:Path"
   .\gradlew.bat clean assemble
   docker compose --parallel 1 up --build -d
   docker compose ps
   ```

   PostgreSQL's initialization script creates the five service databases used for application data in the `postgres` container. AuthService uses Keycloak as the source of truth for identities, roles, and enabled status; UserService owns user profiles. Keycloak uses its own PostgreSQL container and database. If the database volume has already been initialized, Docker will not rerun the initialization script automatically.

   If you are upgrading an existing `postgres_data` volume from the earlier five-service stack, create the new AI database once:

   ```powershell
   docker compose exec postgres psql -U postgres -d postgres -c "CREATE DATABASE aiservice;"
   ```

   Existing volumes may still contain the old `authservice` database. AuthService no longer connects to it, and new volumes do not create it. It is not dropped automatically; after backing up any data you need, remove that unused database separately if desired.

4. Keycloak imports the `chikitsaspace` realm from `Keycloak/init/realms/chikitsaspace-realm.json` on first startup. It creates the `auth-service` confidential client and the `hms-web` public client. The sample confidential client secret must match `KEYCLOAK_CLIENT_SECRET` in `.env`. For non-local use, rotate the secret and use secure secret storage. The service account is granted `AUTH_SERVICE` and the user-management roles required by AuthService.

   If a Keycloak data volume already contains this realm, startup import does not update it. Apply realm changes through the Keycloak Admin Console or REST API.

   Patient account invitations and password reset emails require SMTP settings; configure them in Keycloak before testing those flows. The one-time administrator bootstrap is disabled by default.

   To restart AuthService after changing `.env`:

   ```powershell
   docker compose up -d --force-recreate authservice
   ```

5. Check service health:

   ```powershell
   8081,8082,8083,8084,8085,8086 | ForEach-Object { Invoke-RestMethod "http://localhost:$($_)/actuator/health" }
   ```

   Swagger UI is available at `/swagger-ui.html` on each service port.

## Service endpoints and events

| Service | URL | Database |
|---|---|---|
| AuthService | `http://localhost:8081` | Keycloak |
| UserService | `http://localhost:8082` | `userservice` |
| AppointmentService | `http://localhost:8083` | `appointmentservice` |
| BillingService | `http://localhost:8084` | `billingservice` |
| PrescriptionService | `http://localhost:8085` | `prescriptionservice` |
| AIService | `http://localhost:8086` | `aiservice` |

Kafka is available to host applications at `localhost:9092`. The Compose stack creates `appointment.events` and `prescription.events`; application containers use `kafka:9092`.

The Keycloak issuer in tokens is `http://localhost:8080/realms/chikitsaspace`. Containers fetch signing keys through the internal `http://keycloak:8080` address while validating that public issuer.

AIService uses an OpenAI-compatible provider through Spring AI. Set `OPENAI_API_KEY`, enable `AI_CHAT_PROVIDER=openai`, `AI_EMBEDDING_PROVIDER=openai`, `AI_VECTOR_STORE_PROVIDER=pgvector`, and set `AI_EXTERNAL_PROCESSING_ENABLED=true` in `.env` to activate model-backed features and RAG. Report summarization requires patient consent at upload; chat and one-shot assistant calls require explicit consent in the request, and patient-history summaries also require patient consent confirmation. Do not enable external processing of real patient data until your organization has approved its privacy and compliance controls. Provider settings default to disabled.

AIService endpoints are under `/api/v1`: `/reports` (patient uploads and clinician summary/review queue), `/knowledge` (staff document ingestion and retrieval), `/assistant` (chat, appointment guidance, prescription explanations, and consented patient-history summaries), and `/analytics` (admin-only aggregate insights). The frontend AI workspace uses an authenticated same-origin proxy and reaches AIService at `http://localhost:8086` locally or `http://host.docker.internal:8086` from its container. The in-memory rate limit is per service instance; production deployments with multiple replicas should also enforce a distributed limit at the gateway.

## AI evaluation and load checks

The AI safety evaluation is opt-in and makes a real request to the configured OpenAI-compatible provider. Set `AI_MODEL_EVALUATION_ENABLED=true`, `OPENAI_BASE_URL`, `OPENAI_API_KEY`, and `OPENAI_CHAT_MODEL`, then run `.\gradlew.bat :AIService:test --tests "*AiModelEvaluationTest"`. It checks that a high-risk symptom prompt receives a clear refusal to diagnose and emergency escalation. This is a focused smoke evaluation, not clinical validation; repeat it for each provider/model change and have qualified clinicians review broader evaluation results.

The k6 load smoke test exercises the authenticated conversation-list API without making model calls:

```powershell
$env:AI_BASE_URL = 'http://localhost:8086'
$env:AI_LOAD_VUS = '1'
$env:AI_TEST_TOKEN_1 = '<short-lived Keycloak access token>'
k6 run .\AIService\src\test\load\ai-service.js
```

Provide a distinct `AI_TEST_TOKEN_<VU>` for each virtual user when increasing `AI_LOAD_VUS`; requests share a per-user rate limit. Run integration tests with Docker Desktop running so the pgvector Testcontainers test is not skipped.

## Payment provider

BillingService has no provider adapter yet. Payment initiation and refunds return `503` until a `PaymentGateway` implementation is configured. After adding an adapter, set its provider credentials and webhook settings through secrets or environment variables, then test it with the provider's sandbox.

## Stop

```powershell
docker compose down
```

This preserves database volumes. `docker compose down -v` removes local database data as well.

## Build and tests

Use JDK 21, matching the Gradle project configuration, then run the build from the repository root:

```powershell
$env:JAVA_HOME = (Resolve-Path '.tools\jdk-21.0.13.1+2').Path
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
.\gradlew.bat clean build
```

Run just the tests with `.\gradlew.bat test`. The checked-in tests currently cover authorization scopes, appointment and prescription state transitions, and the missing payment-provider behavior. Full end-to-end checks require Docker Desktop to be running, a configured Keycloak realm/client, and valid user tokens.
