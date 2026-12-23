import { NextRequest } from 'next/server';
import { proxyCareTeamRequest } from '../proxy';

export async function GET(request: NextRequest) {
  return proxyCareTeamRequest(request, 'users', '/api/v1/departments');
}
