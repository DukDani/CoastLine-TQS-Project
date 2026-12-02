-- US1.2 (CL-40): the first admin is created from configuration (ADMIN_EMAIL / ADMIN_PASSWORD), not by signing up,
-- so it has no birth date. BR1 (16 or over) is still checked for every sign-up by SignUpService.
ALTER TABLE app_user ALTER COLUMN birth_date DROP NOT NULL;
