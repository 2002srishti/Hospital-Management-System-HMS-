import Link from 'next/link';
import { ArrowLeft, ArrowRight, HeartPulse, ShieldCheck } from 'lucide-react';

export default async function LoginPage({ searchParams }: { searchParams?: Promise<{ error?: string }> }) {
  const params = await searchParams;
  const errorMessage = params?.error === 'patient_setup'
    ? 'We could not finish setting up this patient account. Confirm that your email is verified and your profile has a first and last name, then try again. If the problem continues, contact your administrator.'
    : params?.error === 'sign_in' ? 'Sign-in could not be completed. Please try again.' : '';
  return <main className="auth-page">
    <div className="auth-aside"><Link className="brand brand-light" href="/"><span className="brand-mark"><HeartPulse size={20}/></span> chikitsa<span>space</span></Link><div className="auth-message"><span className="auth-spark">✳</span><h1>Care feels better<br/>when we&apos;re <em>connected.</em></h1><p>Your care team and your health, all in one thoughtful place.</p></div><span className="aside-caption"><ShieldCheck size={16}/> Your health information stays protected</span></div>
    <section className="auth-main"><Link className="back-link" href="/"><ArrowLeft size={16}/> Back to home</Link><div className="auth-form-wrap"><div className="auth-symbol"><HeartPulse size={23}/></div><div className="eyebrow">WELCOME TO CHIKITSASPACE</div><h2>Sign in to continue</h2><p className="auth-subtitle">Your care is waiting right where you left it.</p>{errorMessage && <p role="alert" className="auth-error">{errorMessage}</p>}
      <a className="button button-primary auth-continue" href="/api/auth/login">Continue securely <ArrowRight size={17}/></a>
      <div className="auth-divider auth-provider-divider"><span/><small>OR</small><span/></div>
      <a className="google-button" href="/api/auth/login?provider=google"><GoogleMark/>Continue with Google</a>
      <p className="google-note">New patients can create an account with Google. Staff accounts must be set up by an administrator.</p>
      <div className="secure-note"><ShieldCheck size={17}/> Your sign-in is protected by ChikitsaSpace.</div><div className="auth-divider"><span/> <small>NEED ACCESS?</small> <span/></div><p className="access-copy">Patients can register through the secure sign-in screen. Your care team can help you set up access.</p><Link className="auth-home-link" href="/">Explore ChikitsaSpace <ArrowRight size={15}/></Link></div><div className="auth-foot">© 2026 ChikitsaSpace <span>·</span> Care, with a little more heart.</div></section>
  </main>;
}

function GoogleMark() {
  return <svg aria-hidden="true" viewBox="0 0 48 48" width="19" height="19"><path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5Z" transform="translate(0 5)"/><path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.88c-.58 2.96-2.26 5.48-4.72 7.18l7.65 5.93c4.47-4.13 7.17-10.2 7.17-17.58Z"/><path fill="#FBBC05" d="M10.53 28.59a14.4 14.4 0 0 1 0-9.18l-7.98-6.19a23.92 23.92 0 0 0 0 21.56l7.98-6.19Z" transform="translate(0 5)"/><path fill="#34A853" d="M24 48c6.47 0 11.9-2.13 15.87-5.87l-7.65-5.93c-2.13 1.43-4.85 2.3-8.22 2.3-6.26 0-11.57-4.22-13.46-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48Z" transform="translate(0 -5)"/></svg>;
}
