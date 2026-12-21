CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS hstore;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE medical_reports (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL,
    owner_subject VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    extracted_text TEXT NOT NULL,
    external_processing_consent BOOLEAN NOT NULL DEFAULT FALSE,
    summary_json TEXT,
    status VARCHAR(32) NOT NULL,
    reviewed_by VARCHAR(255),
    review_note TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    reviewed_at TIMESTAMPTZ
);

CREATE INDEX idx_medical_reports_owner_created
    ON medical_reports (owner_subject, created_at DESC);
CREATE INDEX idx_medical_reports_patient_created
    ON medical_reports (patient_id, created_at DESC);

CREATE TABLE knowledge_documents (
    id UUID PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
    source_name VARCHAR(255) NOT NULL,
    uploaded_by VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_knowledge_documents_status
    ON knowledge_documents (status, created_at DESC);

CREATE TABLE ai_conversations (
    id UUID PRIMARY KEY,
    owner_subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_ai_conversations_owner_updated
    ON ai_conversations (owner_subject, updated_at DESC);

CREATE TABLE ai_messages (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL REFERENCES ai_conversations(id) ON DELETE CASCADE,
    role VARCHAR(16) NOT NULL,
    content TEXT NOT NULL,
    external_processing_consent BOOLEAN NOT NULL DEFAULT FALSE,
    citations_json TEXT NOT NULL DEFAULT '[]',
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_ai_messages_conversation_created
    ON ai_messages (conversation_id, created_at);
