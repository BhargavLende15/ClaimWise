CREATE TABLE policies (
    id UUID PRIMARY KEY,
    policy_number VARCHAR(40) NOT NULL UNIQUE,
    customer_id UUID NOT NULL REFERENCES users (id),
    policy_type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    plan_name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    coverage_amount NUMERIC(14, 2) NOT NULL,
    deductible NUMERIC(14, 2) NOT NULL,
    max_claim_limit NUMERIC(14, 2) NOT NULL,
    effective_from DATE NOT NULL,
    effective_until DATE NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_policy_amounts CHECK (coverage_amount > 0 AND deductible >= 0 AND max_claim_limit > 0),
    CONSTRAINT chk_policy_dates CHECK (effective_until >= effective_from)
);

CREATE INDEX idx_policies_customer_id ON policies (customer_id);
CREATE INDEX idx_policies_status ON policies (status);
CREATE INDEX idx_policies_type ON policies (policy_type);
CREATE INDEX idx_policies_effective_dates ON policies (effective_from, effective_until);

CREATE TABLE policy_coverages (
    policy_id UUID NOT NULL REFERENCES policies (id) ON DELETE CASCADE,
    display_order INTEGER NOT NULL,
    coverage_item VARCHAR(240) NOT NULL,
    PRIMARY KEY (policy_id, display_order)
);

CREATE INDEX idx_policy_coverages_policy_id ON policy_coverages (policy_id);

CREATE TABLE policy_exclusions (
    policy_id UUID NOT NULL REFERENCES policies (id) ON DELETE CASCADE,
    display_order INTEGER NOT NULL,
    exclusion_item VARCHAR(240) NOT NULL,
    PRIMARY KEY (policy_id, display_order)
);

CREATE INDEX idx_policy_exclusions_policy_id ON policy_exclusions (policy_id);

CREATE TABLE claims (
    id UUID PRIMARY KEY,
    claim_number VARCHAR(40) NOT NULL UNIQUE,
    policy_id UUID NOT NULL REFERENCES policies (id),
    customer_id UUID NOT NULL REFERENCES users (id),
    assigned_officer_id UUID REFERENCES users (id),
    assigned_investigator_id UUID REFERENCES users (id),
    status VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    incident_date DATE NOT NULL,
    incident_location VARCHAR(200) NOT NULL,
    claimed_amount NUMERIC(14, 2) NOT NULL,
    submitted_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_claim_amount CHECK (claimed_amount > 0)
);

CREATE INDEX idx_claims_customer_id ON claims (customer_id);
CREATE INDEX idx_claims_policy_id ON claims (policy_id);
CREATE INDEX idx_claims_status ON claims (status);
CREATE INDEX idx_claims_assigned_officer_id ON claims (assigned_officer_id);
CREATE INDEX idx_claims_assigned_investigator_id ON claims (assigned_investigator_id);
CREATE INDEX idx_claims_created_at ON claims (created_at);
CREATE INDEX idx_claims_incident_date ON claims (incident_date);

CREATE TABLE claim_status_history (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims (id) ON DELETE CASCADE,
    from_status VARCHAR(40),
    to_status VARCHAR(40) NOT NULL,
    changed_by_id UUID NOT NULL REFERENCES users (id),
    note VARCHAR(1000),
    changed_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_claim_status_history_claim_id_changed_at ON claim_status_history (claim_id, changed_at);
