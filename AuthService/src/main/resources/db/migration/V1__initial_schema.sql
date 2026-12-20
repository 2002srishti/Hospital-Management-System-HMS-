CREATE TABLE user_role_mappings (
    id UUID PRIMARY KEY,
    keycloak_user_id VARCHAR(64) NOT NULL,
    user_role VARCHAR(32) NOT NULL,
    account_status VARCHAR(32) NOT NULL,
    CONSTRAINT uk_user_role_mapping UNIQUE (keycloak_user_id, user_role)
);

CREATE INDEX idx_role_mapping_user ON user_role_mappings(keycloak_user_id);
