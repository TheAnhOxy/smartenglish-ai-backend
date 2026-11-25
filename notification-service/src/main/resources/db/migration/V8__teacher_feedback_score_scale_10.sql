-- Điểm bài tập lớp chấm theo thang 10: bỏ hậu tố "/100" trong thông báo nhận xét của giáo viên
UPDATE notification.templates
SET body_vi = 'Giáo viên {{teacherName}} đã chấm điểm bài tập {{assignmentTitle}}: {{score}} điểm. Hãy mở xem chi tiết nhận xét nhé!',
    body_en = 'Teacher {{teacherName}} reviewed your submission: {{score}} points.'
WHERE slug = 'teacher_feedback';

-- Sửa luôn các thông báo đã gửi để danh sách thông báo hiển thị đúng điểm
UPDATE notification.notifications
SET content = regexp_replace(content, ': ([0-9]+(\.[0-9]+)?)/100\.', ': \1 điểm.')
WHERE content LIKE 'Giáo viên % đã chấm điểm bài tập %/100.%';
