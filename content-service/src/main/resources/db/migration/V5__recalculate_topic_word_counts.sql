-- V5: Cập nhật lại word_count chuẩn xác cho toàn bộ topics theo số lượng từ vựng thực tế trong content.words
UPDATE content.topics t
SET word_count = (
    SELECT COUNT(w.id)
    FROM content.words w
    WHERE w.topic_id = t.id
);
