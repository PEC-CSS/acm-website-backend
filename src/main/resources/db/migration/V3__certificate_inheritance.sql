-- Add the JPA discriminator for the certificate single-table hierarchy.
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS certificate_kind VARCHAR(31);

UPDATE certificates c
SET certificate_kind = CASE
    WHEN c.team_name IS NOT NULL OR EXISTS (
        SELECT 1 FROM events e WHERE e.id = c.event_id AND e.event_type = 'TEAM'
    ) THEN 'TEAM'
    ELSE 'INDIVIDUAL'
END
WHERE c.certificate_kind IS NULL;

ALTER TABLE certificates ALTER COLUMN certificate_kind SET DEFAULT 'INDIVIDUAL';
ALTER TABLE certificates ALTER COLUMN certificate_kind SET NOT NULL;
