CREATE TABLE policy_validation_results (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims (id) ON DELETE CASCADE,
    policy_id UUID NOT NULL REFERENCES policies (id),
    evaluated_by_id UUID NOT NULL REFERENCES users (id),
    overall_status VARCHAR(25) NOT NULL,
    claimed_amount NUMERIC(14, 2) NOT NULL,
    deductible_applied NUMERIC(14, 2) NOT NULL,
    max_claim_limit NUMERIC(14, 2) NOT NULL,
    coverage_amount NUMERIC(14, 2) NOT NULL,
    eligible_amount NUMERIC(14, 2) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    evaluated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_policy_validations_claim_id_at ON policy_validation_results (claim_id, evaluated_at);

CREATE TABLE policy_validation_checks (
    id UUID PRIMARY KEY,
    validation_id UUID NOT NULL REFERENCES policy_validation_results (id) ON DELETE CASCADE,
    rule_code VARCHAR(60) NOT NULL,
    label VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL,
    message VARCHAR(600) NOT NULL,
    display_order INTEGER NOT NULL
);

CREATE INDEX idx_policy_validation_checks_val_id ON policy_validation_checks (validation_id);

CREATE TABLE fraud_risk_assessments (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims (id) ON DELETE CASCADE,
    evaluated_by_id UUID NOT NULL REFERENCES users (id),
    risk_score INTEGER NOT NULL,
    risk_level VARCHAR(20) NOT NULL,
    disclaimer VARCHAR(300) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    evaluated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_fraud_risk_score CHECK (risk_score >= 0 AND risk_score <= 100)
);

CREATE INDEX idx_fraud_assessments_claim_id_at ON fraud_risk_assessments (claim_id, evaluated_at);
CREATE INDEX idx_fraud_assessments_risk_level ON fraud_risk_assessments (risk_level);

CREATE TABLE fraud_risk_indicators (
    id UUID PRIMARY KEY,
    assessment_id UUID NOT NULL REFERENCES fraud_risk_assessments (id) ON DELETE CASCADE,
    indicator_code VARCHAR(60) NOT NULL,
    title VARCHAR(140) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    score_contribution INTEGER NOT NULL,
    explanation VARCHAR(800) NOT NULL,
    evidence_reference VARCHAR(500),
    display_order INTEGER NOT NULL
);

CREATE INDEX idx_fraud_indicators_assessment_id ON fraud_risk_indicators (assessment_id);
