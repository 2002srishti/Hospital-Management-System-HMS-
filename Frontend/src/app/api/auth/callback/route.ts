import { NextRequest, NextResponse } from 'next/server';

export async function GET(request: NextRequest) {
  const code = request.nextUrl.searchParams.get('code');
  const state = request.nextUrl.searchParams.get('state');
  const expected = request.cookies.get('oidc_state')?.value;
  const verifier = request.cookies.get('oidc_verifier')?.value;
  if (!code || !state || !expected || state !== expected || !verifier) return NextResponse.redirect(new URL('/login?error=sign_in', request.url));
  const base = `${process.env.KEYCLOAK_INTERNAL_URL || process.env.NEXT_PUBLIC_KEYCLOAK_URL || 'http://localhost:8080'}/realms/${process.env.NEXT_PUBLIC_KEYCLOAK_REALM || 'chikitsaspace'}/protocol/openid-connect`;
  const tokenResponse = await fetch(`${base}/token`, { method: 'POST', headers: { 'content-type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams({ grant_type: 'authorization_code', client_id: process.env.NEXT_PUBLIC_KEYCLOAK_CLIENT_ID || 'hms-web', code, redirect_uri: `${request.nextUrl.origin}/api/auth/callback`, code_verifier: verifier }), cache: 'no-store' });
  if (!tokenResponse.ok) return NextResponse.redirect(new URL('/login?error=sign_in', request.url));
  let tokens = await tokenResponse.json();
  const appRoles = ['SUPER_ADMIN', 'ADMIN', 'DOCTOR', 'RECEPTIONIST', 'LAB_TECHNICIAN', 'PHARMACIST', 'PATIENT'];
  const defaultKeycloakRoles = new Set(['offline_access', 'uma_authorization', `default-roles-${(process.env.NEXT_PUBLIC_KEYCLOAK_REALM || 'chikitsaspace').toLowerCase()}`]);
  const readRoles = (accessToken: string): string[] => {
    const payload = accessToken.split('.')[1];
    if (!payload) throw new Error('Invalid access token');
    const claims = JSON.parse(Buffer.from(payload, 'base64url').toString());
    return Array.isArray(claims.realm_access?.roles) ? claims.realm_access.roles : [];
  };
  let roles: string[];
  try { roles = readRoles(tokens.access_token); }
  catch { return NextResponse.redirect(new URL('/login?error=sign_in', request.url)); }
  let role = appRoles.find((candidate) => roles.includes(candidate));
  let patientProfileChecked = false;

  // Unassigned human accounts are registered as patients through AuthService,
  // which also creates the matching UserService profile. Service identities
  // and unknown custom roles are never silently converted to patient accounts.
  if (!role && roles.every((candidate) => defaultKeycloakRoles.has(candidate))) {
    const authUrl = `${process.env.AUTH_API_URL || process.env.NEXT_PUBLIC_AUTH_API_URL || 'http://localhost:8081'}/api/v1/auth/register`;
    let registration: Response;
    try {
      registration = await fetch(authUrl, { method: 'POST', headers: { authorization: `Bearer ${tokens.access_token}`, 'content-type': 'application/json' }, body: JSON.stringify({}), cache: 'no-store' });
    } catch {
      return NextResponse.redirect(new URL('/login?error=patient_setup', request.url));
    }
    if (!registration.ok) return NextResponse.redirect(new URL('/login?error=patient_setup', request.url));
    patientProfileChecked = true;

    if (tokens.refresh_token) {
      try {
        const refreshed = await fetch(`${base}/token`, { method: 'POST', headers: { 'content-type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams({ grant_type: 'refresh_token', client_id: process.env.NEXT_PUBLIC_KEYCLOAK_CLIENT_ID || 'hms-web', refresh_token: tokens.refresh_token }), cache: 'no-store' });
        if (!refreshed.ok) return NextResponse.redirect(new URL('/login?error=patient_setup', request.url));
        tokens = { ...tokens, ...await refreshed.json() };
        roles = readRoles(tokens.access_token);
        role = appRoles.find((candidate) => roles.includes(candidate));
      } catch {
        return NextResponse.redirect(new URL('/login?error=patient_setup', request.url));
      }
    }
  }

  if (!role) return NextResponse.redirect(new URL('/unauthorized', request.url));
  if (role === 'PATIENT' && !patientProfileChecked) {
    try {
      const registration = await fetch(`${process.env.AUTH_API_URL || process.env.NEXT_PUBLIC_AUTH_API_URL || 'http://localhost:8081'}/api/v1/auth/register`, {
        method: 'POST', headers: { authorization: `Bearer ${tokens.access_token}`, 'content-type': 'application/json' },
        body: JSON.stringify({}), cache: 'no-store'
      });
      if (!registration.ok) return NextResponse.redirect(new URL('/login?error=patient_setup', request.url));
    } catch {
      return NextResponse.redirect(new URL('/login?error=patient_setup', request.url));
    }
  }
  const response = NextResponse.redirect(new URL(`/dashboard/${role.toLowerCase().replaceAll('_', '-')}`, request.url));
  response.cookies.set('hms_access', tokens.access_token, { httpOnly: true, secure: request.nextUrl.protocol === 'https:', sameSite: 'lax', path: '/', maxAge: tokens.expires_in || 300 });
  if (tokens.refresh_token) response.cookies.set('hms_refresh', tokens.refresh_token, { httpOnly: true, secure: request.nextUrl.protocol === 'https:', sameSite: 'lax', path: '/', maxAge: tokens.refresh_expires_in || 1800 });
  response.cookies.delete('oidc_state'); response.cookies.delete('oidc_verifier');
  return response;
}
