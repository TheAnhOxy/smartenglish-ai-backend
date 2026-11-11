-- =====================================================================
-- MIGRATION V4: Add attachment and system reference title fields to teacher.assignments
-- Also drop restrictive assignment_type check constraint to support HOMEWORK, EXAM, DOCUMENT, etc.
-- =====================================================================

ALTER TABLE teacher.assignments DROP CONSTRAINT IF EXISTS assignments_assignment_type_check;

ALTER TABLE teacher.assignments ADD COLUMN IF NOT EXISTS reference_title VARCHAR(500);
ALTER TABLE teacher.assignments ADD COLUMN IF NOT EXISTS attachment_url TEXT;
ALTER TABLE teacher.assignments ADD COLUMN IF NOT EXISTS attachment_name VARCHAR(500);

