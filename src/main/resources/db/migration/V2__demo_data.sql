-- demo data for local testing. password for all users: Password123!
INSERT INTO users (email, password_hash, role, created_at) VALUES
    ('member1@example.com', '$2y$10$2czbjbU4A3KJDWy9jxJKIuQxTgv5Q/jgijjJ5pEaj8jBsQCMyFifa', 'MEMBER', now()),
    ('member2@example.com', '$2y$10$2czbjbU4A3KJDWy9jxJKIuQxTgv5Q/jgijjJ5pEaj8jBsQCMyFifa', 'MEMBER', now()),
    ('admin@example.com',   '$2y$10$2czbjbU4A3KJDWy9jxJKIuQxTgv5Q/jgijjJ5pEaj8jBsQCMyFifa', 'ADMIN',  now());

-- amounts in cents
INSERT INTO invoices (member_id, amount, currency, invoice_status, due_date, created_at) VALUES
    ((SELECT id FROM users WHERE email = 'member1@example.com'), 4999, 'EUR', 'DRAFT', CURRENT_DATE + 14, now()),
    ((SELECT id FROM users WHERE email = 'member1@example.com'), 2500, 'EUR', 'DRAFT', CURRENT_DATE + 30, now()),
    ((SELECT id FROM users WHERE email = 'member2@example.com'), 4999, 'EUR', 'DRAFT', CURRENT_DATE + 14, now());
