CREATE TABLE loan_applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    applicant_name VARCHAR(120) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    national_id VARCHAR(80),
    monthly_income DECIMAL(12, 2) NOT NULL,
    monthly_expenses DECIMAL(12, 2) NOT NULL,
    requested_amount DECIMAL(12, 2) NOT NULL,
    purpose VARCHAR(500) NOT NULL,
    livelihood_type VARCHAR(120),
    residence_stability_months INT NOT NULL,
    has_bank_account BOOLEAN NOT NULL,
    reference_name VARCHAR(120),
    reference_phone VARCHAR(30),
    guarantor_name VARCHAR(120),
    guarantor_phone VARCHAR(30),
    consent_to_data_use BOOLEAN NOT NULL,
    status VARCHAR(20) NOT NULL,
    risk_band VARCHAR(20) NOT NULL,
    informal_score INT NOT NULL,
    max_eligible_amount DECIMAL(12, 2) NOT NULL,
    approved_amount DECIMAL(12, 2),
    officer_note VARCHAR(500),
    submitted_at TIMESTAMP NOT NULL,
    reviewed_at TIMESTAMP NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_loan_applications_status (status),
    INDEX idx_loan_applications_submitted_at (submitted_at)
);

CREATE TABLE loans (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    principal_amount DECIMAL(12, 2) NOT NULL,
    outstanding_amount DECIMAL(12, 2) NOT NULL,
    interest_rate_percent DECIMAL(5, 2) NOT NULL,
    term_months INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    disbursed_at TIMESTAMP NOT NULL,
    closed_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_loans_application_id (application_id),
    INDEX idx_loans_status (status),
    CONSTRAINT fk_loans_application
        FOREIGN KEY (application_id)
        REFERENCES loan_applications (id)
);

CREATE TABLE repayments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    loan_id BIGINT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    paid_at TIMESTAMP NOT NULL,
    note VARCHAR(300),
    PRIMARY KEY (id),
    INDEX idx_repayments_loan_id (loan_id),
    CONSTRAINT fk_repayments_loan
        FOREIGN KEY (loan_id)
        REFERENCES loans (id)
);
