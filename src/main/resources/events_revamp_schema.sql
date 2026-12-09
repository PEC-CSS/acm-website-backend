-- PostgreSQL Migration Script: Events Platform Revamp
-- Run once on existing databases. Safe to re-run, and safe to run before or after deploying.
-- (ddl-auto=update creates the new tables and columns, but never drops a NOT NULL constraint.)

BEGIN;

-- 1. events: nullable description and new columns
ALTER TABLE public.events ALTER COLUMN description DROP NOT NULL;
ALTER TABLE public.events ADD COLUMN IF NOT EXISTS status VARCHAR(32);
ALTER TABLE public.events ADD COLUMN IF NOT EXISTS participant_count INTEGER;
ALTER TABLE public.events ADD COLUMN IF NOT EXISTS attendance_sheet_link TEXT;

UPDATE public.events SET status = CASE WHEN ended THEN 'COMPLETED' ELSE 'UPCOMING' END WHERE status IS NULL;

-- 2. subgroups
CREATE TABLE IF NOT EXISTS public.subgroups (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    logo_url TEXT
);

INSERT INTO public.subgroups (name)
SELECT seed.name
FROM (VALUES ('ML'), ('DEV'), ('CYBER'), ('CP'), ('ACM SOCIALS'), ('WIT')) AS seed(name)
WHERE NOT EXISTS (SELECT 1 FROM public.subgroups);

CREATE TABLE IF NOT EXISTS public.event_subgroups (
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    subgroup_id INTEGER NOT NULL REFERENCES public.subgroups (id) ON DELETE CASCADE,
    PRIMARY KEY (event_id, subgroup_id)
);

-- 3. organizers and presenters
CREATE TABLE IF NOT EXISTS public.event_organizers (
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES public.users (id) ON DELETE CASCADE,
    PRIMARY KEY (event_id, user_id)
);

CREATE TABLE IF NOT EXISTS public.event_presenters (
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES public.users (id) ON DELETE CASCADE,
    PRIMARY KEY (event_id, user_id)
);

-- 4. images and resources
CREATE TABLE IF NOT EXISTS public.event_images (
    id SERIAL PRIMARY KEY,
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    image_url TEXT NOT NULL,
    public_id VARCHAR(255) NOT NULL,
    is_cover BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_event_images_event ON public.event_images (event_id);

CREATE TABLE IF NOT EXISTS public.event_resources (
    id SERIAL PRIMARY KEY,
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    url TEXT NOT NULL,
    type VARCHAR(16) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_event_resources_event ON public.event_resources (event_id);

-- 5. post-event reviews and comments
CREATE TABLE IF NOT EXISTS public.post_event_reviews (
    id SERIAL PRIMARY KEY,
    event_id INTEGER NOT NULL UNIQUE REFERENCES public.events (id) ON DELETE CASCADE,
    went_well TEXT,
    problems_faced TEXT,
    improvements TEXT,
    general_notes TEXT,
    created_by INTEGER NOT NULL REFERENCES public.users (id),
    created_at TIMESTAMP WITHOUT TIME ZONE,
    updated_at TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE IF NOT EXISTS public.event_comments (
    id SERIAL PRIMARY KEY,
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES public.users (id),
    content TEXT NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE,
    updated_at TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX IF NOT EXISTS idx_event_comments_event ON public.event_comments (event_id, created_at);

COMMIT;
