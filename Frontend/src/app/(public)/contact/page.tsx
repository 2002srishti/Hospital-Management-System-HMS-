import Link from 'next/link';
import { ArrowLeft, ArrowRight, Clock3, HeartPulse, Mail, MessageCircle, ShieldCheck } from 'lucide-react';

export const metadata = {
  title: 'Contact | ChikitsaSpace',
  description: 'Get help with your ChikitsaSpace account and care workspace.',
};

export default function ContactPage() {
  return (
    <main className="contact-page">
      <nav className="contact-nav">
        <Link className="brand" href="/"><span className="brand-mark"><HeartPulse size={20} /></span> chikitsa<span>space</span></Link>
        <Link className="contact-back" href="/"><ArrowLeft size={15} /> Back home</Link>
      </nav>

      <section className="contact-hero">
        <div className="eyebrow"><span className="eyebrow-dot" /> WE'RE HERE TO HELP</div>
        <h1>Let’s make care<br />feel <em>connected.</em></h1>
        <p>Questions about your account or workspace? Reach out and our support team will help you find the right next step.</p>
      </section>

      <section className="contact-grid" aria-label="Contact options">
        <article className="contact-card contact-card-primary">
          <span className="contact-icon"><Mail size={20} /></span>
          <span className="contact-label">EMAIL SUPPORT</span>
          <h2>Send us a note</h2>
          <p>For sign-in, account access, or general platform questions.</p>
          <a className="contact-action" href="mailto:support@chikitsaspace.health">support@chikitsaspace.health <ArrowRight size={16} /></a>
        </article>
        <article className="contact-card">
          <span className="contact-icon contact-icon-peach"><MessageCircle size={20} /></span>
          <span className="contact-label">CARE TEAM</span>
          <h2>Need help with care?</h2>
          <p>Your care team can help with appointments, prescriptions, and clinical questions.</p>
          <Link className="contact-action" href="/login">Go to sign in <ArrowRight size={16} /></Link>
        </article>
      </section>

      <aside className="contact-note"><ShieldCheck size={18} /><span><b>Your privacy matters.</b> Please don’t include medical details or sensitive health information in a general support email.</span><Clock3 size={17} /><span>For account access, contact your workspace administrator.</span></aside>
      <footer className="contact-footer"><span>Thoughtful care, made simpler.</span><Link href="/">ChikitsaSpace</Link><span>© 2026 ChikitsaSpace</span></footer>
    </main>
  );
}
