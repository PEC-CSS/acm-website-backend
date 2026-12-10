-- PostgreSQL Migration Script: Hackathon Team Matching
-- Safe to re-run on existing databases.

BEGIN;

CREATE TABLE IF NOT EXISTS public.skill_profiles (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL UNIQUE REFERENCES public.users (id) ON DELETE CASCADE,
    experience_level VARCHAR(32) NOT NULL,
    bio VARCHAR(500),
    looking_for_team BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITHOUT TIME ZONE,
    updated_at TIMESTAMP WITHOUT TIME ZONE
);

CREATE INDEX IF NOT EXISTS idx_skill_profiles_looking_exp
    ON public.skill_profiles (looking_for_team, experience_level);

CREATE TABLE IF NOT EXISTS public.skill_profile_skills (
    profile_id INTEGER NOT NULL REFERENCES public.skill_profiles (id) ON DELETE CASCADE,
    skill VARCHAR(64) NOT NULL,
    PRIMARY KEY (profile_id, skill)
);

CREATE INDEX IF NOT EXISTS idx_skill_profile_skills_skill
    ON public.skill_profile_skills (skill);

CREATE TABLE IF NOT EXISTS public.hackathon_teams (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    lead_id INTEGER NOT NULL REFERENCES public.users (id),
    description VARCHAR(1000),
    max_size INTEGER NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP WITHOUT TIME ZONE,
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT uk_hackathon_teams_event_name UNIQUE (event_id, name)
);

CREATE INDEX IF NOT EXISTS idx_hackathon_teams_event_status
    ON public.hackathon_teams (event_id, status);

CREATE INDEX IF NOT EXISTS idx_hackathon_teams_lead
    ON public.hackathon_teams (lead_id);

CREATE TABLE IF NOT EXISTS public.hackathon_team_needed_skills (
    team_id INTEGER NOT NULL REFERENCES public.hackathon_teams (id) ON DELETE CASCADE,
    skill VARCHAR(64) NOT NULL,
    PRIMARY KEY (team_id, skill)
);

CREATE INDEX IF NOT EXISTS idx_hackathon_team_needed_skills_skill
    ON public.hackathon_team_needed_skills (skill);

CREATE TABLE IF NOT EXISTS public.team_members (
    id SERIAL PRIMARY KEY,
    team_id INTEGER NOT NULL REFERENCES public.hackathon_teams (id) ON DELETE CASCADE,
    event_id INTEGER NOT NULL REFERENCES public.events (id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES public.users (id) ON DELETE CASCADE,
    joined_at TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT uk_team_members_event_user UNIQUE (event_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_team_members_team
    ON public.team_members (team_id);

CREATE INDEX IF NOT EXISTS idx_team_members_user
    ON public.team_members (user_id);

CREATE TABLE IF NOT EXISTS public.team_requests (
    id SERIAL PRIMARY KEY,
    team_id INTEGER NOT NULL REFERENCES public.hackathon_teams (id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES public.users (id) ON DELETE CASCADE,
    type VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    message VARCHAR(500),
    created_at TIMESTAMP WITHOUT TIME ZONE,
    responded_at TIMESTAMP WITHOUT TIME ZONE
);

CREATE INDEX IF NOT EXISTS idx_team_requests_team_status
    ON public.team_requests (team_id, status);

CREATE INDEX IF NOT EXISTS idx_team_requests_user_status
    ON public.team_requests (user_id, status);

CREATE UNIQUE INDEX IF NOT EXISTS uk_team_requests_pending
    ON public.team_requests (team_id, user_id)
    WHERE status = 'PENDING';

COMMIT;
