CREATE TABLE invoices (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    invoice_number VARCHAR(40) NOT NULL UNIQUE,
    patient_id UUID NOT NULL,
    appointment_id UUID NOT NULL UNIQUE,
    total_amount NUMERIC(12,2) NOT NULL,
    paid_amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(24) NOT NULL,
    description VARCHAR(1000),
    due_date DATE
);
CREATE INDEX idx_invoices_patient ON invoices(patient_id);

CREATE TABLE payments (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    invoice_id UUID NOT NULL REFERENCES invoices(id),
    patient_id UUID NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    provider VARCHAR(40) NOT NULL,
    method VARCHAR(24) NOT NULL,
    status VARCHAR(24) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    gateway_reference VARCHAR(120) UNIQUE
);
CREATE INDEX idx_payments_patient ON payments(patient_id);
CREATE INDEX idx_payments_invoice ON payments(invoice_id);
