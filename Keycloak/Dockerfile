# Build an optimized Keycloak image with PostgreSQL support.
FROM quay.io/keycloak/keycloak:26.0 AS builder

ENV KC_DB=postgres

WORKDIR /opt/keycloak

RUN /opt/keycloak/bin/kc.sh build

# Production runtime
FROM quay.io/keycloak/keycloak:26.0

COPY --from=builder /opt/keycloak/ /opt/keycloak/

# Import the ChikitsaSpace realm on startup.
COPY init/realms/ /opt/keycloak/data/import/

ENTRYPOINT ["/opt/keycloak/bin/kc.sh"]
CMD ["start", "--optimized", "--import-realm"]
