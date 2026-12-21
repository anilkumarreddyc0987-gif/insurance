-- Sample users for local development. Run AFTER the application has started once
-- (Flyway creates the tables and roles on first start).
--   admin / Admin@12345      (role ADMIN)
--   agent / Agent@12345      (role AGENT)
-- Passwords are stored as BCrypt hashes. Change them after first login.
USE insurance_db;

INSERT INTO users (username, password_hash, full_name, email, enabled) VALUES
 ('admin', '$2a$10$ckrmjvAXf0NAbQL1M6UsyO/8WcCT37NHIQEkoOSf9sCBoXPNeUt7u', 'Sample Admin', 'admin@example.com', TRUE),
 ('agent', '$2a$10$KhyXimZ0dtHW8GGiJ6PdI.NdLC13dHM.gh3xUDs4dchLuYWNtFzwS', 'Sample Agent', 'agent@example.com', TRUE);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ADMIN' WHERE u.username = 'admin';

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'AGENT' WHERE u.username = 'agent';
