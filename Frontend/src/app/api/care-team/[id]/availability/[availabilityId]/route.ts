import { NextRequest, NextResponse } from 'next/server';
import { proxyCareTeamRequest } from '../../../proxy';

type RouteContext = { params: Promise<{ id: string; availabilityId: string }> };

export async function PUT(request: NextRequest, { params }: RouteContext) {
  const { id, availabilityId } = await params;
  let payload: unknown;
  try {
    payload = await request.json();
  } catch (error) {
    return NextResponse.json({ message: 'Availability request must contain valid JSON.' }, { status: 400 });
  }
  if (typeof payload !== 'object' || payload === null || Array.isArray(payload)) {
    return NextResponse.json({ message: 'Availability request must be a JSON object.' }, { status: 400 });
  }
  return proxyCareTeamRequest(
    request,
    'appointments',
    `/api/v1/availability/${encodeURIComponent(availabilityId)}`,
    { body: { ...payload, doctorId: id } },
  );
}

export async function DELETE(request: NextRequest, { params }: RouteContext) {
  const { availabilityId } = await params;
  return proxyCareTeamRequest(request, 'appointments', `/api/v1/availability/${encodeURIComponent(availabilityId)}`);
}
