-- Seed the platform's default specialized agents. These are global workers
-- available to every organization. Idempotent so re-running is safe.

INSERT INTO agents (name, specialization, description)
VALUES
    ('Backend Agent',  'BACKEND',  'Designs and implements backend services, APIs and domain logic.'),
    ('DevOps Agent',   'DEVOPS',   'Automates builds, containerization, CI/CD pipelines and deployments.'),
    ('Security Agent', 'SECURITY', 'Reviews authentication, authorization and application security posture.'),
    ('Database Agent', 'DATABASE', 'Designs schemas, writes migrations and optimizes database performance.'),
    ('QA Agent',       'QA',       'Creates and executes tests, and validates functional correctness.')
ON CONFLICT DO NOTHING;
