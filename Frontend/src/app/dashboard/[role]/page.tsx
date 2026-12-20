import Dashboard from '@/components/dashboard/dashboard';
import { authorizeDashboard } from '../access';
export default async function RoleDashboard({ params }: { params: Promise<{ role: string }> }) {
  const { role } = await params;
  const {role:authorizedRole,identity}=await authorizeDashboard(role);
  return <Dashboard role={authorizedRole} identity={identity} />;
}
