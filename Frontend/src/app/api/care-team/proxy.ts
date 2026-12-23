import { cookies } from 'next/headers';
import { NextRequest, NextResponse } from 'next/server';

type Backend = 'users' | 'appointments';
type ProxyOptions = { method?: string; body?: unknown };

export async function proxyCareTeamRequest(
  request: NextRequest,
  backend: Backend,
  path: string,
  options: ProxyOptions = {},
) {
  const accessToken = (await cookies()).get('hms_access')?.value;
  if (!accessToken) return NextResponse.json({ message: 'Authentication is required.' }, { status: 401 });

  const baseUrl = backend === 'users'
    ? process.env.USER_SERVICE_URL || process.env.NEXT_PUBLIC_USER_API_URL || 'http://localhost:8082'
    : process.env.APPOINTMENT_SERVICE_URL || process.env.NEXT_PUBLIC_APPOINTMENT_API_URL || 'http://localhost:8083';
  const method = options.method || request.method;
  const headers = new Headers({ authorization: `Bearer ${accessToken}` });
  let body: string | undefined;

  if (options.body !== undefined) {
    body = JSON.stringify(options.body);
    headers.set('content-type', 'application/json');
  } else if (method !== 'GET' && method !== 'HEAD' && method !== 'DELETE') {
    body = await request.text();
    const contentType = request.headers.get('content-type');
    if (contentType) headers.set('content-type', contentType);
  }

  try {
    const response = await fetch(new URL(path, `${baseUrl.replace(/\/+$/, '')}/`), {
      method,
      headers,
      body,
      cache: 'no-store',
    });
    if (response.status === 204) return new NextResponse(null, { status: 204 });
    const responseBody = await response.text();
    const responseHeaders = new Headers();
    const contentType = response.headers.get('content-type');
    if (contentType) responseHeaders.set('content-type', contentType);
    return new NextResponse(responseBody, { status: response.status, headers: responseHeaders });
  } catch (error) {
    console.error(`Care-team proxy request to ${backend} service failed for ${path}.`, error);
    return NextResponse.json({ message: 'The service is temporarily unavailable. Please try again.' }, { status: 503 });
  }
}
