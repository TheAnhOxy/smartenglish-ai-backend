-- V4: Thêm cột exercises dạng JSONB để lưu danh sách câu hỏi củng cố của từ vựng
ALTER TABLE content.words ADD COLUMN IF NOT EXISTS exercises JSONB;
