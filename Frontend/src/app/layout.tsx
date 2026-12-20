import type { Metadata } from 'next';
import './globals.css';
import './auth.css';

export const metadata: Metadata = { title: 'ChikitsaSpace | Care, connected', description: 'A calmer way to manage care, appointments and your health.' };

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en"><body>{children}</body></html>;
}
