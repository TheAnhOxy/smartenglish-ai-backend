-- =============================================================================
-- V31: Đảo vị trí đáp án đúng của bài kiểm tra đầu vào
-- V25 seed cả 15 câu có đáp án đúng là A (lựa chọn đầu tiên) → chọn A hết là được 100% / C1.
-- Xoay thứ tự 4 lựa chọn của từng câu để đáp án đúng rải đều A/B/C/D, gán lại id A-D theo vị trí mới
-- và cập nhật correctAnswer tương ứng. Chỉ đụng câu còn đúng dạng seed (4 lựa chọn, đáp án "A")
-- nên câu quản trị viên đã sửa tay được giữ nguyên.
-- =============================================================================

UPDATE content.exams e
SET questions = (
    SELECT jsonb_agg(
        CASE
            WHEN t.q->>'correctAnswer' = 'A'
                 AND jsonb_typeof(t.q->'options') = 'array'
                 AND jsonb_array_length(t.q->'options') = 4
            THEN jsonb_set(
                    jsonb_set(
                        t.q,
                        '{options}',
                        (
                            -- Vị trí mới k lấy lựa chọn cũ (k + 4 - target) % 4 → lựa chọn cũ số 0 (đáp án đúng) rơi vào vị trí target
                            SELECT jsonb_agg(
                                       (t.q->'options'->((k + 4 - tg.target) % 4)) || jsonb_build_object('id', chr(65 + k))
                                       ORDER BY k)
                            FROM generate_series(0, 3) AS k
                        )
                    ),
                    '{correctAnswer}',
                    to_jsonb(chr(65 + tg.target))
                 )
            ELSE t.q
        END
        ORDER BY t.ord)
    FROM jsonb_array_elements(e.questions) WITH ORDINALITY AS t(q, ord)
    -- Vị trí đáp án đúng cho câu 1..15: C A D B B D A C D B C A B D C (A3 B4 C4 D4)
    CROSS JOIN LATERAL (
        SELECT (ARRAY[2, 0, 3, 1, 1, 3, 0, 2, 3, 1, 2, 0, 1, 3, 2])[(((t.ord - 1) % 15) + 1)::int] AS target
    ) tg
),
    updated_at = NOW()
WHERE e.category = 'PLACEMENT'
  AND jsonb_typeof(e.questions) = 'array'
  AND jsonb_array_length(e.questions) > 0;
