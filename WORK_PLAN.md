# HMS integration work plan

This file tracks the requested integration checklist between sessions.

## 1. Java 21 build — complete

- Eclipse Temurin JDK 21.0.13.1 is installed under the ignored project-local `.tools` directory.
- The official ZIP SHA-256 matched its published checksum.
- `.\gradlew.bat clean build` completed successfully with all configured module tests passing.

## 2. Service infrastructure — files prepared, runtime verification pending

- Root `docker-compose.yml` starts PostgreSQL databases for stateful services, Kafka, Keycloak and all six services.
- PostgreSQL init SQL creates `userservice`, `appointmentservice`, `billingservice`, `prescriptionservice`, and `aiservice`; AuthService uses Keycloak for identity, roles, and enabled status and has no application database.
- Kafka init creates `appointment.events` and `prescription.events`.
- `docker compose config --quiet` passed.
- Docker Engine was unavailable, so the containers and Flyway migrations have not been started or verified.

## 3. Keycloak — import prepared, runtime verification pending

- `Keycloak/init/realms/chikitsaspace-realm.json` defines the `chikitsaspace` realm, project roles, the confidential `auth-service` client and public `hms-web` client.
- The Auth Service service account has `AUTH_SERVICE` and the user-management permissions used by AuthService.
- AuthService refresh and revoke requests now use the public web client ID; Admin API operations continue to use the confidential client.
- Verify realm import, client credentials, role claims, and token issuer after Docker is available.

## 4. Container wiring and health checks — prepared, runtime verification pending

- Dockerfiles exist for all six services, and Compose uses internal service DNS names.
- Actuator dependencies and Compose health checks are configured.
- Build and health checks have not run because JDK 21 and Docker Engine are unavailable.

## 5. Payment provider — awaiting provider selection

- BillingService has a `PaymentGateway` contract and fails closed with HTTP 503 when there is no adapter.
- Razorpay was recommended for an India-based project because it has no setup or annual maintenance fee; live transactions still incur processing fees.
- Implement the provider adapter after provider selection and sandbox credentials are available.

## 6. Automated tests — regression tests added, execution pending

- Tests cover AuthService self-scope checks, appointment status transitions, prescription status transitions, and missing payment-adapter behavior.
- The regression tests compile and pass under JDK 21.
- Add database/Kafka integration tests and run the registration-to-appointment-to-prescription-to-billing flow after infrastructure is available.
