ALTER TABLE user_profiles
    ADD COLUMN specialization VARCHAR(120),
    ADD COLUMN experience_years INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN consultation_fee NUMERIC(10, 2) NOT NULL DEFAULT 0.00;

ALTER TABLE user_profiles
    ADD CONSTRAINT chk_user_profiles_experience_non_negative CHECK (experience_years >= 0),
    ADD CONSTRAINT chk_user_profiles_consultation_fee_non_negative CHECK (consultation_fee >= 0);
