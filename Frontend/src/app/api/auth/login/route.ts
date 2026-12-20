import { NextRequest, NextResponse } from 'next/server';
import { createHash, randomBytes } from 'crypto';

const base = () => `${process.env.NEXT_PUBLIC_KEYCLOAK_URL || 'http://localhost:8080'}/realms/${process.env.NEXT_PUBLIC_KEYCLOAK_REALM || 'chikitsaspace'}/protocol/openid-connect`;
export async function GET(request: NextRequest) {
  const provider = request.nextUrl.searchParams.get('provider');
  if (provider && provider !== 'google') return NextResponse.redirect(new URL('/login?error=sign_in', request.url));
  const verifier = randomBytes(32).toString('base64url');
  const state = randomBytes(24).toString('base64url');
  const challenge = createHash('sha256').update(verifier).digest('base64url');
  const callback = `${request.nextUrl.origin}/api/auth/callback`;
  const url = new URL(`${base()}/auth`);
  url.search = new URLSearchParams({ client_id: process.env.NEXT_PUBLIC_KEYCLOAK_CLIENT_ID || 'hms-web', redirect_uri: callback, response_type: 'code', scope: 'openid profile email', state, code_challenge: challenge, code_challenge_method: 'S256' }).toString();
  if (provider === 'google') url.searchParams.set('kc_idp_hint', process.env.KEYCLOAK_GOOGLE_IDP_ALIAS || 'google');
  const response = NextResponse.redirect(url);
  response.cookies.set('oidc_state', state, { httpOnly: true, secure: request.nextUrl.protocol === 'https:', sameSite: 'lax', path: '/', maxAge: 600 });
  response.cookies.set('oidc_verifier', verifier, { httpOnly: true, secure: request.nextUrl.protocol === 'https:', sameSite: 'lax', path: '/', maxAge: 600 });
  return response;
}
