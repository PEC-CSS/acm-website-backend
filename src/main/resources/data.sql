-- Seed data for local development (demo certificate events)

INSERT INTO events (id, event_type, title, branch, description, start_date, end_date, ended, related_link, venue, mailing, mailing_started_at)
VALUES (1, 'INDIVIDUAL', 'Demo Individual Certificate Event', 'DEVELOPMENT', 'Certificate demo for a single participant', '2026-12-08 10:00:00', '2026-12-09 10:00:00', false, '', 'Auditorium', false, NULL)
ON CONFLICT DO NOTHING;

INSERT INTO individual_events (id)
VALUES (1)
ON CONFLICT DO NOTHING;

INSERT INTO events (id, event_type, title, branch, description, start_date, end_date, ended, related_link, venue, mailing, mailing_started_at)
VALUES (2, 'TEAM', 'Demo Team Certificate Event', 'DEVELOPMENT', 'Certificate demo for a team', '2026-12-08 10:00:00', '2026-12-09 10:00:00', false, '', 'Auditorium', false, NULL)
ON CONFLICT DO NOTHING;

INSERT INTO team_events (id, team_size)
VALUES (2, 2)
ON CONFLICT DO NOTHING;

INSERT INTO users (id, name, email, password, batch, branch, display_picture, student_id, verified, designation, xp_total, is_passout)
VALUES (1, 'Ayush Alok Dubey', 'ayushalokdubey@gmail.com', '$2a$10$flz6mYi4mo1RCw4YgheMRO5T90yNPQujsDaZ.6pCM2W4Il2uX9REm', 2024, 'CSE', NULL, 24009001, true, 'Member', 0, false)
ON CONFLICT DO NOTHING;

INSERT INTO users (id, name, email, password, batch, branch, display_picture, student_id, verified, designation, xp_total, is_passout)
VALUES (2, 'Ayush Dubey', 'ayushdubey.bt24cse@pec.edu.in', '$2a$10$flz6mYi4mo1RCw4YgheMRO5T90yNPQujsDaZ.6pCM2W4Il2uX9REm', 2024, 'CSE', NULL, 24009002, true, 'Core', 0, false)
ON CONFLICT DO NOTHING;

INSERT INTO users (id, name, email, password, batch, branch, display_picture, student_id, verified, designation, xp_total, is_passout)
VALUES (3, 'IITM Student', '24f2004275@ds.study.iitm.ac.in', '$2a$10$flz6mYi4mo1RCw4YgheMRO5T90yNPQujsDaZ.6pCM2W4Il2uX9REm', 2024, 'CSE', NULL, 24009003, true, 'ImplementationBody', 0, false)
ON CONFLICT DO NOTHING;

INSERT INTO users (id, name, email, password, batch, branch, display_picture, student_id, verified, designation, xp_total, is_passout)
VALUES (4, 'Dummy Ayush', 'dummyayush2006@gmail.com', '$2a$10$flz6mYi4mo1RCw4YgheMRO5T90yNPQujsDaZ.6pCM2W4Il2uX9REm', 2024, 'CSE', NULL, 24009004, true, 'ExecutiveBody', 0, false)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (1, 1, 1, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (2, 2, 1, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (3, 3, 1, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (4, 4, 1, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (5, 1, 2, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (6, 2, 2, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (7, 3, 2, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO transactions (id, user_id, event_id, role, date, xp_awarded)
VALUES (8, 4, 2, 'PARTICIPANT', '2026-12-08 10:05:00', 0)
ON CONFLICT DO NOTHING;

INSERT INTO certificates (id, recipient_name, recipient_email, certificate_url, event_id, issue_date, certificate_type, team_name, photo_url, send_status, send_error, last_attempt_at, certificate_kind)
VALUES (1, 'Ayush Alok Dubey', 'ayushalokdubey@gmail.com', NULL, 2, '2026-12-09', 'PARTICIPATION', 'Team Alpha', NULL, 'PENDING', NULL, NULL, 'TEAM')
ON CONFLICT DO NOTHING;

INSERT INTO certificates (id, recipient_name, recipient_email, certificate_url, event_id, issue_date, certificate_type, team_name, photo_url, send_status, send_error, last_attempt_at, certificate_kind)
VALUES (2, 'Ayush Dubey', 'ayushdubey.bt24cse@pec.edu.in', NULL, 2, '2026-12-09', 'PARTICIPATION', 'Team Alpha', NULL, 'PENDING', NULL, NULL, 'TEAM')
ON CONFLICT DO NOTHING;

INSERT INTO certificates (id, recipient_name, recipient_email, certificate_url, event_id, issue_date, certificate_type, team_name, photo_url, send_status, send_error, last_attempt_at, certificate_kind)
VALUES (3, 'IITM Student', '24f2004275@ds.study.iitm.ac.in', NULL, 2, '2026-12-09', 'PARTICIPATION', 'Team Beta', NULL, 'PENDING', NULL, NULL, 'TEAM')
ON CONFLICT DO NOTHING;

INSERT INTO certificates (id, recipient_name, recipient_email, certificate_url, event_id, issue_date, certificate_type, team_name, photo_url, send_status, send_error, last_attempt_at, certificate_kind)
VALUES (4, 'Dummy Ayush', 'dummyayush2006@gmail.com', NULL, 2, '2026-12-09', 'PARTICIPATION', 'Team Beta', NULL, 'PENDING', NULL, NULL, 'TEAM')
ON CONFLICT DO NOTHING;
