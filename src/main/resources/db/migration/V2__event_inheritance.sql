-- Event inheritance migration - PostgreSQL (production)
-- Replaces the flat is_team_event / team_size columns on events with a JOINED
-- inheritance hierarchy: a base events table plus individual_events and
-- team_events tables linked by primary key. Safe to re-run where possible.

-- 1. Add the discriminator column to the base table and backfill it.
ALTER TABLE events ADD COLUMN IF NOT EXISTS event_type VARCHAR(31);
UPDATE events
SET event_type = CASE WHEN is_team_event THEN 'TEAM' ELSE 'INDIVIDUAL' END
WHERE event_type IS NULL;
ALTER TABLE events ALTER COLUMN event_type SET NOT NULL;

-- 2. Create the subtype tables.
CREATE TABLE IF NOT EXISTS individual_events (
    id INTEGER PRIMARY KEY REFERENCES events (id)
);

CREATE TABLE IF NOT EXISTS team_events (
    id        INTEGER PRIMARY KEY REFERENCES events (id),
    team_size INTEGER
);

-- 3. Backfill subtype rows from the legacy columns.
INSERT INTO individual_events (id)
SELECT id FROM events WHERE event_type = 'INDIVIDUAL'
ON CONFLICT DO NOTHING;

INSERT INTO team_events (id, team_size)
SELECT id, team_size FROM events WHERE event_type = 'TEAM'
ON CONFLICT DO NOTHING;

-- 4. Drop the now-redundant legacy columns.
ALTER TABLE events DROP COLUMN IF EXISTS is_team_event;
ALTER TABLE events DROP COLUMN IF EXISTS team_size;
