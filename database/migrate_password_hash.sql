USE job_portal;
-- Run once on an existing installation before starting the BCrypt-enabled version.
ALTER TABLE users MODIFY password_hash VARCHAR(255) NOT NULL;
