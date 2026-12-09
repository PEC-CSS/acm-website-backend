-- Certificate automation schema migration - PostgreSQL (production)
-- Covers: certificates, templates, certificate_type, is_team_event, team_size, photo_url.
-- Safe to re-run: tables use IF NOT EXISTS and columns use ADD COLUMN IF NOT EXISTS.

CREATE TABLE IF NOT EXISTS templates (
    id                 BIGSERIAL PRIMARY KEY,
    template_name      VARCHAR(255),
    template_pdf_path  VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS certificates (
    id                BIGSERIAL PRIMARY KEY,
    recipient_name    VARCHAR(255),
    recipient_email   VARCHAR(255),
    certificate_url   VARCHAR(255),
    event_id          INTEGER REFERENCES events (id),
    issue_date        VARCHAR(255),
    certificate_type  VARCHAR(50) DEFAULT 'PARTICIPATION',
    team_name         VARCHAR(255),
    photo_url         VARCHAR(1024)
);

-- Event-level certificate configuration
ALTER TABLE events ADD COLUMN IF NOT EXISTS template_id BIGINT REFERENCES templates (id);
ALTER TABLE events ADD COLUMN IF NOT EXISTS is_team_event BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE events ADD COLUMN IF NOT EXISTS team_size INTEGER;

-- Certificate-level metadata
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS certificate_type VARCHAR(50) DEFAULT 'PARTICIPATION';
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS team_name VARCHAR(255);
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS photo_url VARCHAR(1024);

CREATE INDEX IF NOT EXISTS idx_certificates_event_id ON certificates (event_id);
CREATE INDEX IF NOT EXISTS idx_certificates_recipient_email ON certificates (recipient_email);
