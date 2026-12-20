import Link from 'next/link';
import { ArrowLeft, HeartPulse, ShieldAlert } from 'lucide-react';

export default function UnauthorizedPage() {
  return <main className="unauthorized-page"><Link className="brand" href="/"><span className="brand-mark"><HeartPulse size={20}/></span> chikitsa<span>space</span></Link><section className="unauthorized-card"><span className="unauthorized-icon"><ShieldAlert size={25}/></span><div className="eyebrow">ACCOUNT ACCESS</div><h1>We couldn't find a workspace for this account.</h1><p>Please contact your care team or system administrator to confirm your account has a ChikitsaSpace role.</p><Link className="button button-primary" href="/login"><ArrowLeft size={16}/> Return to sign in</Link></section></main>;
}
