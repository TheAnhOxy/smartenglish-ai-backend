-- V11: Ensure 4 system curriculum courses have created_by = 1 (System / Admin)
UPDATE content.courses
SET created_by = 1
WHERE id IN (1, 2, 3, 4);
