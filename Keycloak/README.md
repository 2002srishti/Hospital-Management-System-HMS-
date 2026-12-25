# Keycloak local setup

This folder starts Keycloak with a PostgreSQL database for normal local development.

## Deploy on Render

The `Dockerfile` builds an optimized Keycloak 26 image with PostgreSQL support and imports the realm JSON files at startup. In Render, create a Web Service named `medicore-keycloak` using **Docker**, branch `main`, region **Oregon (US West)**, and **Free** compute for initial testing. Set **Root Directory** to `Keycloak` and **Dockerfile Path** to `Dockerfile`. The local Compose files remain for development and are not used by this service.

Add these environment variables in the Render service settings:

| Variable | Value |
| --- | --- |
| `KC_DB` | `postgres` |
| `KC_DB_URL` | `jdbc:postgresql://dpg-dcm01bifngtc73e29mk0-a:5432/keycloakdb` |
| `KC_DB_USERNAME` | `medicore_user` |
| `KC_DB_PASSWORD` | Rotated Render database password; set in Render only |
| `KC_HTTP_ENABLED` | `true` |
| `KC_PROXY_HEADERS` | `xforwarded` |
| `KC_BOOTSTRAP_ADMIN_USERNAME` | Your chosen admin username |
| `KC_BOOTSTRAP_ADMIN_PASSWORD` | Strong, unique password; set in Render only |
| `KC_HOSTNAME` | The assigned HTTPS URL for this Render service |

Use the Render PostgreSQL **internal** connection details for `KC_DB_URL`, `KC_DB_USERNAME`, and `KC_DB_PASSWORD`. Replace the example URL if Render shows a different internal host or database name. Do not add database or admin passwords to this repository.

After the frontend is deployed, update the `hms-web` client’s `redirectUris` and `webOrigins` in `init/realms/chikitsaspace-realm.json` to the deployed frontend origin, then redeploy or update the client in the Keycloak admin console. Until then, those entries remain configured for local development.

## Requirements

- Docker with the Compose plugin

## Start

From this folder, run:

```sh
sh start.sh
```

Open `http://localhost:8080`. The default local administrator credentials are `admin` / `admin_dev_password`; the PostgreSQL and Keycloak database credentials are in `.env`. Change these values for your environment.

On Windows, you can also run `docker compose up -d` and `docker compose down` directly.

## Realm imports

Put Keycloak realm export JSON files in `init/realms/`. The container imports them on startup with `--import-realm`.

## HMS service clients

Auth Service uses the confidential Keycloak client configured by `KEYCLOAK_CLIENT_ID` and `KEYCLOAK_CLIENT_SECRET` for Keycloak Admin API operations. Enable service accounts and client credentials for this client, and grant only the realm-management permissions required for user and role provisioning.

The same client credentials are the default for Auth Service's service-token provider. The service account token must include the `AUTH_SERVICE` realm role so User Service can authorize `POST /api/v1/internal/users/provision`. If the Keycloak admin client and the User Service provisioning client should have different privileges, set `KEYCLOAK_SERVICE_CLIENT_ID` and `KEYCLOAK_SERVICE_CLIENT_SECRET` to a dedicated client with only the `AUTH_SERVICE` role.

Self-registration requires a valid user access token with `email_verified`, `given_name`, and `family_name` claims. It assigns the `PATIENT` role; callers cannot choose their own role. Staff accounts are created by an authenticated administrator through Auth Service.

The first `SUPER_ADMIN` is created through `POST /api/v1/auth/bootstrap/admin`. This endpoint is disabled by default. For the initial setup only, set `ADMIN_BOOTSTRAP_ENABLED=true` and provide a strong `ADMIN_BOOTSTRAP_SECRET`, then send it in the `X-Admin-Bootstrap-Secret` header with the administrator's email, first name, and last name. The bootstrap closes after Keycloak accepts the invitation request; disable the endpoint and remove the secret after setup. `SUPER_ADMIN` is a Keycloak realm role and a User Service profile type. The normal staff creation and role assignment routes cannot create another `SUPER_ADMIN`.

## Swagger UI and API specifications

Each Spring service serves Swagger UI at `/swagger-ui.html` and OpenAPI JSON at `/v3/api-docs`. The UI loads the checked-in OpenAPI 3.1 specification from `/api-specs/`.

| Service | Local Swagger UI | Specification |
| --- | --- | --- |
| Auth Service | `http://localhost:8081/swagger-ui.html` | `/api-specs/authservice.yaml` |
| User Service | `http://localhost:8082/swagger-ui.html` | `/api-specs/userservice.yaml` |
| Appointment Service | `http://localhost:8083/swagger-ui.html` | `/api-specs/appointmentservice.yaml` |
| Billing Service | `http://localhost:8084/swagger-ui.html` | `/api-specs/billingservice.yaml` |
| Prescription Service | `http://localhost:8085/swagger-ui.html` | `/api-specs/prescriptionservice.yaml` |

## Stop

Run `sh stop.sh` or `docker compose down`. Database data stays in the `keycloak_postgres_data` volume. To remove the database volume as well, run `docker compose down -v`.
