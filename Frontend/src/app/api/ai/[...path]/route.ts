import { cookies } from 'next/headers';
import { NextRequest, NextResponse } from 'next/server';

const uuid = '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}';

function isAllowedEndpoint(path: string, method: string) {
  const routes: Record<string, RegExp[]> = {
    GET: [
      /^api\/v1\/assistant\/conversations$/,
      new RegExp(`^api/v1/assistant/conversations/${uuid}/messages$`),
      /^api\/v1\/reports\/me$/,
      /^api\/v1\/reports\/review-queue$/,
      new RegExp(`^api/v1/reports/${uuid}$`),
      /^api\/v1\/knowledge\/documents$/,
      /^api\/v1\/knowledge\/search$/,
      /^api\/v1\/analytics\/overview$/,
    ],
    POST: [
      /^api\/v1\/assistant\/chat$/,
      new RegExp(`^api/v1/assistant/appointments/${uuid}/guidance$`),
      new RegExp(`^api/v1/assistant/prescriptions/${uuid}/explanation$`),
      new RegExp(`^api/v1/assistant/patients/${uuid}/history-summary$`),
      /^api\/v1\/reports$/,
      new RegExp(`^api/v1/reports/${uuid}/summarize$`),
      /^api\/v1\/knowledge\/documents$/,
      /^api\/v1\/analytics\/report$/,
    ],
    PATCH: [new RegExp(`^api/v1/reports/${uuid}/review$`)],
    DELETE: [new RegExp(`^api/v1/assistant/conversations/${uuid}$`)],
  };
  return routes[method]?.some((route) => route.test(path)) ?? false;
}

export async function GET(request: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return proxy(request, context);
}

export async function POST(request: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return proxy(request, context);
}

export async function PATCH(request: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return proxy(request, context);
}

export async function DELETE(request: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return proxy(request, context);
}

async function proxy(request: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  const { path: segments } = await context.params;
  const path = segments.map((segment) => encodeURIComponent(segment)).join('/');
  if (!isAllowedEndpoint(path, request.method)) {
    return NextResponse.json({ message: 'This AI Service endpoint is not available through the frontend.' }, { status: 404 });
  }

  const accessToken = (await cookies()).get('hms_access')?.value;
  if (!accessToken) return NextResponse.json({ message: 'Authentication is required.' }, { status: 401 });

  const baseUrl = process.env.AI_SERVICE_URL || 'http://localhost:8086';
  const headers = new Headers({ authorization: `Bearer ${accessToken}` });
  const contentType = request.headers.get('content-type');
  if (contentType) headers.set('content-type', contentType);
  const body = ['GET', 'HEAD', 'DELETE'].includes(request.method) ? undefined : await request.arrayBuffer();

  try {
    const response = await fetch(
      new URL(`${path}${request.nextUrl.search}`, `${baseUrl.replace(/\/+$/, '')}/`),
      { method: request.method, headers, body, cache: 'no-store' },
    );
    if (response.status === 204) return new NextResponse(null, { status: 204 });
    const responseBody = await response.text();
    const responseHeaders = new Headers();
    const responseType = response.headers.get('content-type');
    if (responseType) responseHeaders.set('content-type', responseType);
    return new NextResponse(responseBody, { status: response.status, headers: responseHeaders });
  } catch (error) {
    console.error(`AI Service proxy request failed for ${path}.`, error);
    return NextResponse.json({ message: 'AI Service is temporarily unavailable. Please try again.' }, { status: 503 });
  }
}
