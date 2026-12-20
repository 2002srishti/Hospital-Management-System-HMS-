import { notFound } from 'next/navigation';
import Dashboard from '@/components/dashboard/dashboard';
import { authorizeDashboard, permittedSections } from '../../access';

export default async function SectionPage({params}:{params:Promise<{role:string;section:string}>}){
 const {role,section}=await params; const {role:authorizedRole,identity}=await authorizeDashboard(role);
 if(!permittedSections[authorizedRole]?.includes(section))notFound();
 return <Dashboard role={authorizedRole} section={section} identity={identity}/>;
}
