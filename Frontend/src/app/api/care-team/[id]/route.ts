import { NextRequest } from 'next/server';
import { proxyCareTeamRequest } from '../proxy';

type RouteContext = { params: Promise<{ id: string }> };

export async function GET(request: NextRequest, { params }: RouteContext) {
  const { id } = await params;
  return proxyCareTeamRequest(request, 'users', `/api/v1/care-team/${encodeURIComponent(id)}`);
}

export async function PUT(request: NextRequest, { params }: RouteContext) {
  const { id } = await params;
  return proxyCareTeamRequest(request, 'users', `/api/v1/care-team/${encodeURIComponent(id)}`);
}

export async function PATCH(request: NextRequest, { params }: RouteContext) {
  const { id } = await params;
  return proxyCareTeamRequest(request, 'users', `/api/v1/care-team/${encodeURIComponent(id)}/status`);
}
