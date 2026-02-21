-- Modify the server_logs table to use bigserial for the id column
-- Note: You cannot directly ALTER a column to bigserial type
-- Instead, we need to:
-- 1. Drop any constraints on the id column
-- 2. Change the column type to bigint
-- 3. Add a sequence
-- 4. Set the default value to use the sequence

-- First, check if there are any constraints on the id column and drop them
-- (You may need to adjust this based on your actual constraints)
ALTER TABLE server_logs DROP CONSTRAINT IF EXISTS server_logs_pk;

-- Change the column type to bigint
ALTER TABLE server_logs ALTER COLUMN id TYPE bigint;

-- Create a sequence for the id column
CREATE SEQUENCE IF NOT EXISTS server_logs_id_seq;

-- Set the sequence to start from the maximum id value + 1
SELECT setval('server_logs_id_seq', COALESCE((SELECT MAX(id) FROM server_logs), 0) + 1, false);

-- Set the default value for the id column to use the sequence
ALTER TABLE server_logs ALTER COLUMN id SET DEFAULT nextval('server_logs_id_seq');

-- Add the primary key constraint back
ALTER TABLE server_logs ADD CONSTRAINT server_logs_pk PRIMARY KEY (id);

-- Make the sequence owned by the id column so it gets dropped when the column is dropped
ALTER SEQUENCE server_logs_id_seq OWNED BY server_logs.id;