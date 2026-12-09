-- Certificate automation schema migration - SQLite (local/dev)
-- Covers: certificates, templates, certificate_type, is_team_event, team_size, photo_url.
--
-- NOTE: SQLite does not support "ADD COLUMN IF NOT EXISTS", so run this script
-- exactly once on a database that predates the certificate automation feature.
-- For fresh databases, Hibernate (ddl-auto=update/create) creates everything.

CREATE TABLE IF NOT EXISTS templates (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    template_name      VARCHAR(255),
    template_pdf_path  VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS certificates (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    recipient_name    VARCHAR(255),
    recipient_email   VARCHAR(255),
    certificate_url   VARCHAR(255),
    event_id          INTEGER REFERENCES events (id),
    issue_date        VARCHAR(255),
    certificate_type  VARCHAR(50) DEFAULT 'PARTICIPATION',
    team_name         VARCHAR(255),
    photo_url         VARCHAR(1024)
);

ALTER TABLE events ADD COLUMN template_id INTEGER REFERENCES templates (id);
ALTER TABLE events ADD COLUMN is_team_event BOOLEAN NOT NULL DEFAULT 0;
ALTER TABLE events ADD COLUMN team_size INTEGER;

ALTER TABLE certificates ADD COLUMN certificate_type VARCHAR(50) DEFAULT 'PARTICIPATION';
ALTER TABLE certificates ADD COLUMN team_name VARCHAR(255);
ALTER TABLE certificates ADD COLUMN photo_url VARCHAR(1024);

CREATE INDEX IF NOT EXISTS idx_certificates_event_id ON certificates (event_id);
CREATE INDEX IF NOT EXISTS idx_certificates_recipient_email ON certificates (recipient_email);
