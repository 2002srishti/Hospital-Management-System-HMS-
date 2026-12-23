import { NextRequest, NextResponse } from 'next/server';
import { proxyCareTeamRequest } from '../../proxy';

type RouteContext = { params: Promise<{ id: string }> };

export async function GET(request: NextRequest, { params }: RouteContext) {
  const { id } = await params;
  return proxyCareTeamRequest(request, 'appointments', `/api/v1/availability/doctor/${encodeURIComponent(id)}`);
}

export async function POST(request: NextRequest, { params }: RouteContext) {
  const { id } = await params;
  let payload: unknown;
  try {
    payload = await request.json();
  } catch (error) {
    return NextResponse.json({ message: 'Availability request must contain valid JSON.' }, { status: 400 });
  }
  if (typeof payload !== 'object' || payload === null || Array.isArray(payload)) {
    return NextResponse.json({ message: 'Availability request must be a JSON object.' }, { status: 400 });
  }
  return proxyCareTeamRequest(request, 'appointments', '/api/v1/availability', {
    body: { ...payload, doctorId: id },
  });
}
