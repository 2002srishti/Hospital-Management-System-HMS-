# Keycloak local setup

This folder starts Keycloak with a PostgreSQL database for normal local development.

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
