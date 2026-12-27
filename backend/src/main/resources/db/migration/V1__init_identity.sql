CREATE TABLE roles (
    id UUID PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(200) NOT NULL
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    role_id UUID NOT NULL REFERENCES roles (id),
    enabled BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_users_role_id ON users (role_id);

INSERT INTO roles (id, name, description) VALUES
    ('11111111-1111-4111-8111-111111111111', 'CUSTOMER', 'Policyholder who submits and tracks insurance claims'),
    ('22222222-2222-4222-8222-222222222222', 'CLAIM_OFFICER', 'Reviews claims, assigns work, and records decisions'),
    ('33333333-3333-4333-8333-333333333333', 'INVESTIGATOR', 'Investigates claims that require additional scrutiny'),
    ('44444444-4444-4444-8444-444444444444', 'ADMIN', 'Administers users and platform access');
