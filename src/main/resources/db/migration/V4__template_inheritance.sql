-- Add the JPA discriminator for the template single-table hierarchy.
ALTER TABLE templates ADD COLUMN IF NOT EXISTS template_kind VARCHAR(31);

UPDATE templates SET template_kind = 'INDIVIDUAL' WHERE template_kind IS NULL;

UPDATE templates t
SET template_kind = 'TEAM'
FROM events e
WHERE e.template_id = t.id AND e.event_type = 'TEAM';

ALTER TABLE templates ALTER COLUMN template_kind SET DEFAULT 'INDIVIDUAL';
ALTER TABLE templates ALTER COLUMN template_kind SET NOT NULL;
