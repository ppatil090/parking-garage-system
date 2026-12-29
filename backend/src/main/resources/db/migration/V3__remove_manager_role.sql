-- The manager role is gone (D-012). The made-up manager goes with it. Anyone else who had the role
-- becomes an attendant, which had the same rights. Audit entries stay as they were written.
DELETE FROM app_user WHERE username = 'manager' AND role = 'MANAGER';
UPDATE app_user SET role = 'ATTENDANT' WHERE role = 'MANAGER';
ALTER TABLE app_user DROP CONSTRAINT ck_role;
ALTER TABLE app_user ADD CONSTRAINT ck_role CHECK (role IN ('ATTENDANT', 'ADMIN'));
