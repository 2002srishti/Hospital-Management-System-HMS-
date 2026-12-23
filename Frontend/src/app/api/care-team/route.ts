import { NextRequest } from 'next/server';
import { proxyCareTeamRequest } from './proxy';

export async function GET(request: NextRequest) {
  const query = request.nextUrl.searchParams.toString();
  return proxyCareTeamRequest(request, 'users', `/api/v1/care-team${query ? `?${query}` : ''}`);
}

export async function POST(request: NextRequest) {
  return proxyCareTeamRequest(request, 'users', '/api/v1/care-team');
}
