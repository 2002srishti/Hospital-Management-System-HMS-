import { cookies } from 'next/headers';
import { notFound, redirect } from 'next/navigation';

export const roleNames: Record<string, string> = { patient: 'PATIENT', doctor: 'DOCTOR', admin: 'ADMIN', 'super-admin': 'SUPER_ADMIN', receptionist: 'RECEPTIONIST', pharmacist: 'PHARMACIST', 'lab-technician': 'LAB_TECHNICIAN' };
const recognized = ['super-admin', 'admin', 'doctor', 'receptionist', 'lab-technician', 'pharmacist', 'patient'];
export async function authorizeDashboard(role: string) {
 const roleKey=role.toLowerCase(); const expected=roleNames[roleKey]; if(!expected)notFound();
 const token=(await cookies()).get('hms_access')?.value; if(!token)redirect('/login');
 let claims:{exp?:number;name?:string;given_name?:string;family_name?:string;email?:string;preferred_username?:string;phone_number?:string;realm_access?:{roles?:string[]}};
 try { claims=JSON.parse(Buffer.from(token.split('.')[1],'base64url').toString()); } catch { redirect('/login'); }
 if(!claims.exp||claims.exp<=Math.floor(Date.now()/1000))redirect('/login');
 const assigned=(claims.realm_access?.roles||[]).find(r=>recognized.some(k=>roleNames[k]===r));
 const actual=recognized.find(k=>roleNames[k]===assigned); if(!actual)redirect('/unauthorized'); if(actual!==roleKey)redirect(`/dashboard/${actual}`);
 const identity={name:claims.name||[claims.given_name,claims.family_name].filter(Boolean).join(' ')||claims.preferred_username||'Account user',email:claims.email||'',username:claims.preferred_username||'',phone:claims.phone_number||''};
 return {role:expected,roleKey,identity};
}
export const permittedSections:Record<string,string[]>={
 PATIENT:['appointments','care-team','prescriptions','billing','health-records','ai-tools','settings','profile'],
 DOCTOR:['appointments','patients','prescriptions','availability','ai-tools','settings','profile'],
 ADMIN:['users','doctors','appointments','departments','billing','reports','ai-tools','settings','profile'],
 SUPER_ADMIN:['users','doctors','appointments','departments','billing','reports','ai-tools','settings','profile'],
 RECEPTIONIST:['appointments','patients','doctors','billing','settings','profile'],
 PHARMACIST:['prescriptions','patients','settings','profile'],
 LAB_TECHNICIAN:['lab-queue','patients','settings','profile']
};
