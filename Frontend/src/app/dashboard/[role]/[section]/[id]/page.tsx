import { notFound } from 'next/navigation';
import Dashboard from '@/components/dashboard/dashboard';
import { authorizeDashboard, permittedSections } from '../../../access';

export default async function RecordPage({params}:{params:Promise<{role:string;section:string;id:string}>}){
 const {role,section,id}=await params; const {role:authorizedRole,identity}=await authorizeDashboard(role);
 if(!permittedSections[authorizedRole]?.includes(section)||section==='settings'||section==='profile')notFound();
 return <Dashboard role={authorizedRole} section={section} recordId={id} identity={identity}/>;
}
