CREATE TABLE IF NOT EXISTS external_certificate_batches (
    event_id    INTEGER PRIMARY KEY REFERENCES events (id) ON DELETE CASCADE,
    csv_content TEXT NOT NULL
);
