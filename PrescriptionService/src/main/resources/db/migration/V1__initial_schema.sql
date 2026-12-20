CREATE TABLE prescriptions (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    patient_id UUID NOT NULL,
    doctor_id UUID NOT NULL,
    appointment_id UUID NOT NULL UNIQUE,
    diagnosis VARCHAR(500) NOT NULL,
    notes VARCHAR(2000),
    status VARCHAR(24) NOT NULL
);
CREATE INDEX idx_prescriptions_patient ON prescriptions(patient_id, created_at);
CREATE INDEX idx_prescriptions_doctor ON prescriptions(doctor_id, created_at);

CREATE TABLE prescription_items (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    prescription_id UUID NOT NULL REFERENCES prescriptions(id) ON DELETE CASCADE,
    medicine_name VARCHAR(160) NOT NULL,
    dosage VARCHAR(100) NOT NULL,
    frequency VARCHAR(32) NOT NULL,
    duration INTEGER NOT NULL,
    duration_unit VARCHAR(16) NOT NULL,
    instructions VARCHAR(500)
);
CREATE INDEX idx_prescription_items_parent ON prescription_items(prescription_id);
