# ChikitsaSpace web

Next.js App Router frontend for the ChikitsaSpace hospital management system.

## Run locally

```powershell
Copy-Item .env.example .env.local
npm install
npm run dev
```

The app runs at `http://localhost:3000`. The Keycloak realm needs the `hms-web` public client with that callback origin. The defaults in `.env.example` match the repository's local Compose setup. Start Keycloak and the backend separately using the root `LOCAL_DEVELOPMENT.md` instructions.

## Run the frontend in Docker

Start the Keycloak and backend services from the repository root first. Then, from the repository root, build and start the production frontend container:

```powershell
docker compose -f Frontend/docker-compose.yml up --build -d
```

Open `http://localhost:3000`. The frontend container reaches Keycloak and AuthService through `host.docker.internal`; browser redirects continue to use `http://localhost:8080`. To stop the frontend, run:

```powershell
docker compose -f Frontend/docker-compose.yml down
```

If you copied `.env.example` to `.env.local` and changed its values, include `--env-file Frontend/.env.local` before `-f` in the Compose command so those values reach the build arguments and server-side API proxy. The image uses Next.js standalone output and runs as a non-root user. Public `NEXT_PUBLIC_*` values are supplied as Docker build arguments because Next.js embeds them in the browser bundle at build time. Use `KEYCLOAK_INTERNAL_URL`, `DOCKER_AUTH_API_URL`, `DOCKER_USER_SERVICE_URL`, and `DOCKER_APPOINTMENT_SERVICE_URL` to change server-to-server endpoints without changing browser-facing URLs.

## Pages

- `/` — public introduction and sign-in entry
- `/login` — redirects to Keycloak using authorization code flow with PKCE
- `/dashboard/patient`, `/dashboard/doctor`, `/dashboard/admin`, `/dashboard/super-admin`, `/dashboard/receptionist`, `/dashboard/lab-technician`, `/dashboard/pharmacist` — role-specific workspace shells based on the roles in AuthService
- `/dashboard/admin/doctors`, `/dashboard/super-admin/doctors`, `/dashboard/receptionist/doctors` — care-team directory with live search, filters, profile management, status updates, and doctor availability
- `/api/care-team` and `/api/care-team/[id]/availability` — authenticated same-origin proxies to UserService and AppointmentService
- `/api/auth/login`, `/api/auth/callback`, `/api/auth/logout` — server-side OIDC redirect, code exchange, and sign-out routes

Dashboard cards and appointment rows use illustrative sample content. The care-team directory reads live UserService profiles and departments; create, edit, activate/deactivate, and doctor-availability actions call UserService and AppointmentService through authenticated same-origin API routes. Creating a staff profile does not create its Keycloak login account, and deactivating its profile does not disable a linked Keycloak login; account credentials and status remain managed separately by AuthService. On sign-in, identities without an application role are registered as patients through AuthService; this requires a verified email, first and last name, and running AuthService/UserService. AuthService assigns the `PATIENT` realm role and provisions the patient profile before the frontend refreshes its token. Other application roles are preserved. The API base URLs are documented in `.env.example`. BillingService returns 503 for payment initiation until a payment gateway adapter is configured.

## Structure

- `src/app` owns routes and global styles.
- `src/components/dashboard` contains the shared dashboard shell; role navigation and summary cards are selected from the backend role.
- `src/components/features` retains domain modules for patient, appointment, billing, prescription and user screens.
- `src/services`, `src/shared`, `src/providers`, `src/stores`, and `src/config` remain the integration boundaries for API clients and shared application state.
- `public` and `tests` retain the existing static asset and test layout.

The scaffold was missing its Next.js package/configuration and route components; those were added without changing the established feature and shared directory layout.
