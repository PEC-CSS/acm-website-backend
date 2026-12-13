-- Event inheritance migration - PostgreSQL (production)
-- Adds a JOINED inheritance hierarchy: a base events table plus
-- individual_events and team_events tables linked by primary key.

-- Existing events predate event types and are individual events.
ALTER TABLE events ADD COLUMN IF NOT EXISTS event_type VARCHAR(31);
UPDATE events SET event_type = 'INDIVIDUAL' WHERE event_type IS NULL;
ALTER TABLE events ALTER COLUMN event_type SET DEFAULT 'INDIVIDUAL';
ALTER TABLE events ALTER COLUMN event_type SET NOT NULL;

-- Create subtype tables.
CREATE TABLE IF NOT EXISTS individual_events (
    id INTEGER PRIMARY KEY REFERENCES events (id)
);

CREATE TABLE IF NOT EXISTS team_events (
    id        INTEGER PRIMARY KEY REFERENCES events (id),
    team_size INTEGER
);

-- Backfill existing rows. Legacy event tables do not contain team metadata.
INSERT INTO individual_events (id)
SELECT id FROM events WHERE event_type = 'INDIVIDUAL'
ON CONFLICT DO NOTHING;

INSERT INTO team_events (id)
SELECT id FROM events WHERE event_type = 'TEAM'
ON CONFLICT DO NOTHING;

-- Remove columns left by any earlier flat-event implementation.
ALTER TABLE events DROP COLUMN IF EXISTS is_team_event;
ALTER TABLE events DROP COLUMN IF EXISTS team_size;
