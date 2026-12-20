import { NextRequest, NextResponse } from 'next/server';
export async function GET(request: NextRequest) {
  const base = `${process.env.NEXT_PUBLIC_KEYCLOAK_URL || 'http://localhost:8080'}/realms/${process.env.NEXT_PUBLIC_KEYCLOAK_REALM || 'chikitsaspace'}/protocol/openid-connect/logout`;
  const url = new URL(base); url.searchParams.set('client_id', process.env.NEXT_PUBLIC_KEYCLOAK_CLIENT_ID || 'hms-web'); url.searchParams.set('post_logout_redirect_uri', request.nextUrl.origin);
  const response = NextResponse.redirect(url);
  response.cookies.delete('hms_access'); response.cookies.delete('hms_refresh');
  response.cookies.delete('oidc_state'); response.cookies.delete('oidc_verifier');
  return response;
}
