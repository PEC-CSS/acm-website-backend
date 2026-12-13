-- Add certificate automation tables and event configuration.
CREATE TABLE IF NOT EXISTS templates (
    id                BIGSERIAL PRIMARY KEY,
    template_name     VARCHAR(255),
    template_pdf_path VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS certificates (
    id               BIGSERIAL PRIMARY KEY,
    recipient_name   VARCHAR(255),
    recipient_email  VARCHAR(255),
    certificate_url  VARCHAR(255),
    event_id         INTEGER REFERENCES events (id),
    issue_date       VARCHAR(255),
    certificate_type VARCHAR(50) DEFAULT 'PARTICIPATION',
    team_name        VARCHAR(255),
    photo_url        VARCHAR(1024),
    send_status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    send_error       VARCHAR(1000),
    last_attempt_at  TIMESTAMP
);

ALTER TABLE events ADD COLUMN IF NOT EXISTS template_id BIGINT REFERENCES templates (id);
ALTER TABLE events ADD COLUMN IF NOT EXISTS mailing BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE events ADD COLUMN IF NOT EXISTS mailing_started_at TIMESTAMP;
UPDATE events SET mailing = FALSE WHERE mailing IS NULL;
ALTER TABLE events ALTER COLUMN mailing SET DEFAULT FALSE;
ALTER TABLE events ALTER COLUMN mailing SET NOT NULL;

ALTER TABLE certificates ADD COLUMN IF NOT EXISTS certificate_type VARCHAR(50) DEFAULT 'PARTICIPATION';
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS team_name VARCHAR(255);
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS photo_url VARCHAR(1024);
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS send_status VARCHAR(20) NOT NULL DEFAULT 'PENDING';
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS send_error VARCHAR(1000);
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS last_attempt_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_certificates_event_id ON certificates (event_id);
CREATE INDEX IF NOT EXISTS idx_certificates_recipient_email ON certificates (recipient_email);
CREATE INDEX IF NOT EXISTS idx_certificates_send_status ON certificates (send_status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_certificates_event_recipient
    ON certificates (event_id, recipient_email);
