-- Add the JPA discriminator for the certificate single-table hierarchy.
ALTER TABLE certificates ADD COLUMN IF NOT EXISTS certificate_kind VARCHAR(31);

UPDATE certificates
SET certificate_kind = CASE WHEN team_name IS NOT NULL THEN 'TEAM' ELSE 'INDIVIDUAL' END
WHERE certificate_kind IS NULL;

UPDATE certificates c
SET certificate_kind = 'TEAM'
FROM events e
WHERE e.id = c.event_id AND e.event_type = 'TEAM'
  AND c.certificate_kind = 'INDIVIDUAL';

ALTER TABLE certificates ALTER COLUMN certificate_kind SET DEFAULT 'INDIVIDUAL';
ALTER TABLE certificates ALTER COLUMN certificate_kind SET NOT NULL;
