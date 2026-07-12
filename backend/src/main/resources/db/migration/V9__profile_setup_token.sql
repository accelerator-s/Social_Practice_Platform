ALTER TABLE users ADD COLUMN profile_setup_token_hash VARCHAR(100);
ALTER TABLE users ADD COLUMN profile_setup_expires_at TIMESTAMP;
ALTER TABLE users ADD COLUMN profile_setup_completed_at TIMESTAMP;
