import { dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  output: 'standalone',
  // Keep Turbopack rooted in Frontend instead of walking up to the user's
  // unrelated package-lock.json above this workspace.
  turbopack: { root: dirname(fileURLToPath(import.meta.url)) },
};
export default nextConfig;
