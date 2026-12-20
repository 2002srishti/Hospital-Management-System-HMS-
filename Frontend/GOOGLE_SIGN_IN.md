# Enable Google sign-in and registration

The frontend now sends Google sign-in requests through Keycloak. Google credentials belong in Keycloak, not in the frontend environment or source code.

## Configure Google OAuth

1. In Google Cloud Console, create or select a project and configure the OAuth consent screen. Add your account as a test user while the application is in testing mode.
2. Create an OAuth client with application type **Web application**.
3. In Keycloak, open the `chikitsaspace` realm and select **Identity providers → Add provider → Google**.
4. Copy the **Redirect URI** displayed by Keycloak and add it to the Google OAuth client's **Authorized redirect URIs**. With the default alias it is usually `http://localhost:8080/realms/chikitsaspace/broker/google/endpoint`; use the exact value Keycloak displays.
5. Copy the Google OAuth **Client ID** and **Client secret** into the corresponding fields in Keycloak. Keep the provider alias as `google` (or set `KEYCLOAK_GOOGLE_IDP_ALIAS` in `Frontend/.env.local` to match a custom alias).
6. Keep the default scopes `openid profile email`, enable the provider, enable **Trust Email** so Google's verified email can satisfy the patient-registration check, then save.
7. In Keycloak, open **Authentication → Flows → Browser**. Confirm the **Identity Provider Redirector** execution is enabled with requirement **Alternative**. In a custom Browser flow, place it before the **Forms** sub-flow. This execution handles `kc_idp_hint`; without it Keycloak falls through to the username/password page. Leave its default provider unset if you want only the Google button to redirect directly while regular sign-in continues to show Keycloak.
8. In Google Cloud Console, add the accounts that need access as test users if the OAuth consent screen is still in testing mode.
9. Restart the frontend after changing `.env.local`, then choose **Continue with Google** on `/login`.

## Registration and staff access

On a first Google sign-in, Keycloak brokers the Google account into the realm. The existing frontend callback provisions an unassigned human account as a `PATIENT`; staff roles still need to be assigned by an administrator. Google sign-in uses the same PKCE callback as regular Keycloak sign-in.

To verify the redirect, clicking the Google button should take the browser from `localhost:3000` to `accounts.google.com`. If it stays on the Keycloak username/password page, verify the identity provider is enabled and its alias exactly matches `KEYCLOAK_GOOGLE_IDP_ALIAS` (default `google`), then verify the Browser flow redirector execution above. Keycloak documents that a missing alias falls back to its login form and that `kc_idp_hint` is handled by the redirector execution.

For production, use HTTPS URLs, configure the production callback in Keycloak and Google, publish/verify the OAuth consent screen as required by Google, and keep OAuth secrets only in Keycloak's secret configuration.
