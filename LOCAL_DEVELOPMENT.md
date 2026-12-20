# Local development stack

This Compose stack is for local development only. It starts the five Spring services, PostgreSQL databases, Kafka topics, and Keycloak. Local default passwords are deliberately simple; replace them before exposing any port outside your development machine.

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

   PostgreSQL's initialization script creates the five service databases in the `postgres` container. Keycloak uses its own PostgreSQL container and database. If the database volume has already been initialized, Docker will not rerun the initialization script automatically.

4. Keycloak imports the `chikitsaspace` realm from `Keycloak/init/realms/chikitsaspace-realm.json` on first startup. It creates the `auth-service` confidential client and the `hms-web` public client. The sample confidential client secret must match `KEYCLOAK_CLIENT_SECRET` in `.env`. For non-local use, rotate the secret and use secure secret storage. The service account is granted `AUTH_SERVICE` and the user-management roles required by AuthService.

   If a Keycloak data volume already contains this realm, startup import does not update it. Apply realm changes through the Keycloak Admin Console or REST API.

   Patient account invitations and password reset emails require SMTP settings; configure them in Keycloak before testing those flows. The one-time administrator bootstrap is disabled by default.

   To restart AuthService after changing `.env`:

   ```powershell
   docker compose up -d --force-recreate authservice
   ```

5. Check service health:

   ```powershell
   8081,8082,8083,8084,8085 | ForEach-Object { Invoke-RestMethod "http://localhost:$($_)/actuator/health" }
   ```

   Swagger UI is available at `/swagger-ui.html` on each service port.

## Service endpoints and events

| Service | URL | Database |
|---|---|---|
| AuthService | `http://localhost:8081` | `authservice` |
| UserService | `http://localhost:8082` | `userservice` |
| AppointmentService | `http://localhost:8083` | `appointmentservice` |
| BillingService | `http://localhost:8084` | `billingservice` |
| PrescriptionService | `http://localhost:8085` | `prescriptionservice` |

Kafka is available to host applications at `localhost:9092`. The Compose stack creates `appointment.events` and `prescription.events`; application containers use `kafka:9092`.

The Keycloak issuer in tokens is `http://localhost:8080/realms/chikitsaspace`. Containers fetch signing keys through the internal `http://keycloak:8080` address while validating that public issuer.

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
