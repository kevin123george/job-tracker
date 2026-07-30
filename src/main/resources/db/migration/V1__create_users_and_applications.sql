CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE job_applications (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    company          TEXT NOT NULL,
    role_title       TEXT NOT NULL,
    job_url          TEXT,
    job_description  TEXT,
    status           TEXT NOT NULL DEFAULT 'SAVED',
    applied_date     DATE,
    notes            TEXT,
    ai_summary       TEXT,
    ai_key_skills    TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_job_applications_user_id ON job_applications(user_id);
