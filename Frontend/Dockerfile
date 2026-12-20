# syntax=docker/dockerfile:1
FROM node:22-alpine AS dependencies
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM node:22-alpine AS builder
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1

# NEXT_PUBLIC values are embedded in the browser bundle at build time.
ARG NEXT_PUBLIC_KEYCLOAK_URL=http://localhost:8080
ARG NEXT_PUBLIC_KEYCLOAK_REALM=chikitsaspace
ARG NEXT_PUBLIC_KEYCLOAK_CLIENT_ID=hms-web
ARG NEXT_PUBLIC_AUTH_API_URL=http://localhost:8081
ARG NEXT_PUBLIC_USER_API_URL=http://localhost:8082
ARG NEXT_PUBLIC_APPOINTMENT_API_URL=http://localhost:8083
ARG NEXT_PUBLIC_BILLING_API_URL=http://localhost:8084
ARG NEXT_PUBLIC_PRESCRIPTION_API_URL=http://localhost:8085
ENV NEXT_PUBLIC_KEYCLOAK_URL=$NEXT_PUBLIC_KEYCLOAK_URL \
    NEXT_PUBLIC_KEYCLOAK_REALM=$NEXT_PUBLIC_KEYCLOAK_REALM \
    NEXT_PUBLIC_KEYCLOAK_CLIENT_ID=$NEXT_PUBLIC_KEYCLOAK_CLIENT_ID \
    NEXT_PUBLIC_AUTH_API_URL=$NEXT_PUBLIC_AUTH_API_URL \
    NEXT_PUBLIC_USER_API_URL=$NEXT_PUBLIC_USER_API_URL \
    NEXT_PUBLIC_APPOINTMENT_API_URL=$NEXT_PUBLIC_APPOINTMENT_API_URL \
    NEXT_PUBLIC_BILLING_API_URL=$NEXT_PUBLIC_BILLING_API_URL \
    NEXT_PUBLIC_PRESCRIPTION_API_URL=$NEXT_PUBLIC_PRESCRIPTION_API_URL

COPY --from=dependencies /app/node_modules ./node_modules
COPY . .
RUN npm run build

FROM node:22-alpine AS runner
WORKDIR /app
ENV NODE_ENV=production \
    NEXT_TELEMETRY_DISABLED=1 \
    PORT=3000 \
    HOSTNAME=0.0.0.0

RUN addgroup --system --gid 1001 nodejs \
    && adduser --system --uid 1001 nextjs

COPY --from=builder --chown=nextjs:nodejs /app/public ./public
COPY --from=builder --chown=nextjs:nodejs /app/.next/standalone ./
COPY --from=builder --chown=nextjs:nodejs /app/.next/static ./.next/static

USER nextjs
EXPOSE 3000
CMD ["node", "server.js"]
