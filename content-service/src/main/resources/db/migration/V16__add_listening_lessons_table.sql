-- V16: Tạo bảng quản lý học liệu Nghe hiểu (Listening Lessons)
-- Hỗ trợ đầy đủ: TOEIC Part 1, Part 2, Part 3, Part 4, Hội thoại giao tiếp, Tin tức & Chép chính tả
CREATE TABLE IF NOT EXISTS content.listening_lessons (
    id                      BIGSERIAL PRIMARY KEY,
    title                   VARCHAR(300) NOT NULL,
    description             TEXT,
    cefr_level              VARCHAR(10) NOT NULL DEFAULT 'B1',
    topic                   VARCHAR(100) DEFAULT 'Kinh doanh',
    category                VARCHAR(50) NOT NULL DEFAULT 'CONVERSATION', -- TOEIC_PART_1, TOEIC_PART_2, TOEIC_PART_3, TOEIC_PART_4, CONVERSATION, SHORT_TALK, NEWS_PODCAST, DICTATION
    accent                  VARCHAR(50) DEFAULT 'US Accent',
    duration_sec            INTEGER DEFAULT 60,
    duration                VARCHAR(20) DEFAULT '01:00',
    audio_url               TEXT,
    image_url               TEXT,
    transcript              TEXT,
    synced_transcripts      JSONB DEFAULT '[]'::jsonb,
    voice_config            JSONB DEFAULT '{}'::jsonb,
    questions               JSONB DEFAULT '[]'::jsonb,
    status                  VARCHAR(20) NOT NULL DEFAULT 'published', -- draft, review, published
    author_name             VARCHAR(200) DEFAULT 'Hệ thống SmartEnglish',
    author_email            VARCHAR(200) DEFAULT 'system@smartenglish.vn',
    is_deleted              BOOLEAN DEFAULT FALSE,
    deleted_at              TIMESTAMP WITH TIME ZONE,
    deleted_by              VARCHAR(200),
    created_at              TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_listening_lessons_category ON content.listening_lessons(category);
CREATE INDEX IF NOT EXISTS idx_listening_lessons_cefr_level ON content.listening_lessons(cefr_level);
CREATE INDEX IF NOT EXISTS idx_listening_lessons_topic ON content.listening_lessons(topic);
CREATE INDEX IF NOT EXISTS idx_listening_lessons_status ON content.listening_lessons(status);
CREATE INDEX IF NOT EXISTS idx_listening_lessons_deleted ON content.listening_lessons(is_deleted);
CREATE INDEX IF NOT EXISTS idx_listening_lessons_created_at ON content.listening_lessons(created_at DESC);

-- Seed dữ liệu mẫu chuẩn hóa cho các dạng bài nghe TOEIC và Hội thoại giao tiếp
INSERT INTO content.listening_lessons (
    title, description, cefr_level, topic, category, accent, duration_sec, duration, audio_url, image_url, transcript, synced_transcripts, voice_config, questions, status, author_name, author_email, created_at, updated_at
) VALUES
(
    'TOEIC Part 1: Discussion in the Conference Room',
    'Quan sát hình ảnh phòng họp và chọn câu miêu tả hành động của các đồng nghiệp chính xác nhất.',
    'A2',
    'Kinh doanh',
    'TOEIC_PART_1',
    'US Accent',
    25,
    '00:25',
    'https://images.unsplash.com/photo-1517245386807-bb43f82c33c4?auto=format&fit=crop&w=800&q=80',
    'https://images.unsplash.com/photo-1517245386807-bb43f82c33c4?auto=format&fit=crop&w=800&q=80',
    'Narrator: Look at the photograph marked number one in your test book.
A: A woman is typing on a laptop computer.
B: They are looking at some documents on the table.
C: A man is giving a presentation on a white screen.
D: All chairs around the table are empty.',
    '[
        {"startMs": 0, "endMs": 4000, "text": "Look at the photograph marked number one in your test book.", "textVi": "Nhìn vào bức ảnh được đánh số một trong sách bài thi của bạn.", "speaker": "Narrator"},
        {"startMs": 4500, "endMs": 7500, "text": "(A) A woman is typing on a laptop computer.", "textVi": "(A) Một người phụ nữ đang gõ trên máy tính xách tay.", "speaker": "Speaker 1"},
        {"startMs": 8000, "endMs": 11500, "text": "(B) They are looking at some documents on the table.", "textVi": "(B) Họ đang cùng xem các tài liệu trên bàn.", "speaker": "Speaker 1"},
        {"startMs": 12000, "endMs": 15500, "text": "(C) A man is giving a presentation on a white screen.", "textVi": "(C) Một người đàn ông đang thuyết trình trên màn hình trắng.", "speaker": "Speaker 1"},
        {"startMs": 16000, "endMs": 19500, "text": "(D) All chairs around the table are empty.", "textVi": "(D) Tất cả ghế xung quanh bàn đều đang trống.", "speaker": "Speaker 1"}
    ]'::jsonb,
    '{"mode": "single", "speaker1Name": "Narrator", "speaker1Gender": "male", "speaker1Persona": "male-standard", "speaker1Pitch": 1.0, "speaker1Rate": 0.95}'::jsonb,
    '[
        {
            "id": "q1",
            "question": "Which statement best describes the picture?",
            "options": ["A. A woman is typing on a laptop computer.", "B. They are looking at some documents on the table.", "C. A man is giving a presentation on a white screen.", "D. All chairs around the table are empty."],
            "correctIndex": 1,
            "explanation": "Phương án B chính xác: Bức ảnh chụp mọi người đang tập trung xem xét các tài liệu trên bàn làm việc."
        }
    ]'::jsonb,
    'published',
    'Hệ thống SmartEnglish',
    'system@smartenglish.vn',
    CURRENT_TIMESTAMP - INTERVAL '1 day',
    CURRENT_TIMESTAMP - INTERVAL '1 day'
),
(
    'TOEIC Part 2: Project Submission Deadline',
    'Dạng câu hỏi và câu phản hồi tự nhiên trong môi trường công sở quốc tế.',
    'B1',
    'Công nghệ',
    'TOEIC_PART_2',
    'US Accent',
    20,
    '00:20',
    '',
    '',
    'Question: When will the software update be released to clients?
(A) In the main conference hall.
(B) By the end of next Wednesday.
(C) Yes, the developers fixed the bugs.',
    '[
        {"startMs": 0, "endMs": 3500, "text": "When will the software update be released to clients?", "textVi": "Khi nào bản cập nhật phần mềm sẽ được phát hành tới khách hàng?", "speaker": "Narrator"},
        {"startMs": 4000, "endMs": 6500, "text": "(A) In the main conference hall.", "textVi": "(A) Trong hội trường chính.", "speaker": "Speaker 1"},
        {"startMs": 7000, "endMs": 9500, "text": "(B) By the end of next Wednesday.", "textVi": "(B) Trước cuối ngày thứ Tư tuần sau.", "speaker": "Speaker 1"},
        {"startMs": 10000, "endMs": 13000, "text": "(C) Yes, the developers fixed the bugs.", "textVi": "(C) Vâng, các lập trình viên đã sửa lỗi.", "speaker": "Speaker 1"}
    ]'::jsonb,
    '{"mode": "single", "speaker1Name": "Alex", "speaker1Gender": "male", "speaker1Persona": "male-standard", "speaker1Pitch": 0.98, "speaker1Rate": 0.95}'::jsonb,
    '[
        {
            "id": "q1",
            "question": "When will the software update be released to clients?",
            "options": ["(A) In the main conference hall.", "(B) By the end of next Wednesday.", "(C) Yes, the developers fixed the bugs."],
            "correctIndex": 1,
            "explanation": "Câu hỏi bắt đầu bằng When (Khi nào), câu trả lời (B) chỉ thời gian By the end of next Wednesday là đáp án đúng."
        }
    ]'::jsonb,
    'published',
    'Hệ thống SmartEnglish',
    'system@smartenglish.vn',
    CURRENT_TIMESTAMP - INTERVAL '2 days',
    CURRENT_TIMESTAMP - INTERVAL '2 days'
),
(
    'TOEIC Part 3: Client Presentation Prep',
    'Alex và Sarah trao đổi chuẩn bị slide doanh thu và trả lời thắc mắc của khách hàng doanh nghiệp.',
    'B2',
    'Kinh doanh',
    'TOEIC_PART_3',
    'US Accent',
    35,
    '00:35',
    '',
    '',
    'Alex: Did you finalize the revenue forecast slides for this afternoon''s meeting?
Sarah: Yes, I added the quarterly growth charts and highlighted our top three enterprise clients.
Alex: Great, let''s also prepare quick answers in case they ask about delivery timelines.
Sarah: Don''t worry, our deployment schedule is already detailed in the appendix.',
    '[
        {"startMs": 0, "endMs": 5000, "text": "Did you finalize the revenue forecast slides for this afternoon''s meeting?", "textVi": "Bạn đã hoàn thiện các slide dự báo doanh thu cho cuộc họp chiều nay chưa?", "speaker": "Alex"},
        {"startMs": 5500, "endMs": 11000, "text": "Yes, I added the quarterly growth charts and highlighted our top three enterprise clients.", "textVi": "Rồi, tôi đã bổ sung biểu đồ tăng trưởng theo quý và làm nổi bật 3 khách hàng doanh nghiệp hàng đầu.", "speaker": "Sarah"},
        {"startMs": 11500, "endMs": 16500, "text": "Great, let''s also prepare quick answers in case they ask about delivery timelines.", "textVi": "Tuyệt, chúng ta cũng nên chuẩn bị câu trả lời nhanh phòng trường hợp họ hỏi về tiến độ bàn giao.", "speaker": "Alex"},
        {"startMs": 17000, "endMs": 22500, "text": "Don''t worry, our deployment schedule is already detailed in the appendix.", "textVi": "Đừng lo, lịch trình triển khai đã được nêu rất chi tiết trong phần phụ lục.", "speaker": "Sarah"}
    ]'::jsonb,
    '{"mode": "dialogue", "speaker1Name": "Alex", "speaker1Gender": "male", "speaker1Persona": "male-standard", "speaker1Pitch": 0.96, "speaker1Rate": 0.96, "speaker2Name": "Sarah", "speaker2Gender": "female", "speaker2Persona": "female-warm", "speaker2Pitch": 1.15, "speaker2Rate": 0.93}'::jsonb,
    '[
        {
            "id": "q1",
            "question": "What did Sarah add to the presentation slides?",
            "options": ["Quarterly growth charts", "New pricing packages", "Competitor analysis", "Client contract copies"],
            "correctIndex": 0,
            "explanation": "Sarah xác nhận đã thêm biểu đồ tăng trưởng hàng quý (quarterly growth charts)."
        },
        {
            "id": "q2",
            "question": "Where can the client find information about the delivery schedule?",
            "options": ["In the introduction", "In the appendix", "On the company website", "In the email attachment"],
            "correctIndex": 1,
            "explanation": "Sarah trả lời: deployment schedule is already detailed in the appendix (phần phụ lục)."
        }
    ]'::jsonb,
    'published',
    'Hoàng Thị Mai',
    'mai.ht@gmail.com',
    CURRENT_TIMESTAMP - INTERVAL '3 days',
    CURRENT_TIMESTAMP - INTERVAL '3 days'
),
(
    'TOEIC Part 4: Airport Gate Change Announcement',
    'Thông báo phát thanh tại sân bay về việc thay đổi cửa khởi hành và ưu tiên hành khách lên máy bay.',
    'B1',
    'Du lịch',
    'TOEIC_PART_4',
    'UK Accent',
    30,
    '00:30',
    '',
    '',
    'Narrator: Attention all passengers on flight BA two hundred to London Heathrow. Due to minor tarmac congestion, your departure gate has been moved from gate B twelve to gate C eight. Boarding will commence in approximately twenty minutes, beginning with passengers requiring special assistance and first-class travelers. Please have your boarding passes and identification ready. Thank you for your cooperation.',
    '[
        {"startMs": 0, "endMs": 5500, "text": "Attention all passengers on flight BA two hundred to London Heathrow.", "textVi": "Xin chú ý tất cả hành khách trên chuyến bay BA hai không không đến London Heathrow.", "speaker": "Narrator"},
        {"startMs": 6000, "endMs": 12500, "text": "Due to minor tarmac congestion, your departure gate has been moved from gate B twelve to gate C eight.", "textVi": "Do đường băng ùn tắc nhẹ, cửa khởi hành của quý khách đã chuyển từ cửa B12 sang cửa C8.", "speaker": "Narrator"},
        {"startMs": 13000, "endMs": 19500, "text": "Boarding will commence in approximately twenty minutes, beginning with passengers requiring special assistance and first-class travelers.", "textVi": "Việc lên máy bay sẽ bắt đầu trong khoảng 20 phút nữa, ưu tiên khách cần hỗ trợ đặc biệt và khách khoang hạng nhất.", "speaker": "Narrator"},
        {"startMs": 20000, "endMs": 24000, "text": "Please have your boarding passes and identification ready. Thank you for your cooperation.", "textVi": "Vui lòng chuẩn bị sẵn thẻ lên máy bay và giấy tờ tùy thân. Xin cảm ơn sự hợp tác của quý khách.", "speaker": "Narrator"}
    ]'::jsonb,
    '{"mode": "single", "speaker1Name": "Narrator", "speaker1Gender": "female", "speaker1Persona": "female-british", "speaker1Pitch": 1.12, "speaker1Rate": 0.94}'::jsonb,
    '[
        {
            "id": "q1",
            "question": "What is the announcement mainly about?",
            "options": ["A flight cancellation", "A gate change", "A lost baggage claim", "A ticket price discount"],
            "correctIndex": 1,
            "explanation": "Thông báo thông báo về việc chuyển cửa khởi hành: departure gate has been moved from gate B12 to gate C8."
        },
        {
            "id": "q2",
            "question": "Who will be allowed to board first?",
            "options": ["Economy passengers with small bags", "Frequent flyer members only", "Passengers requiring assistance and first-class travelers", "Flight crew members"],
            "correctIndex": 2,
            "explanation": "Đoạn thông báo nêu rõ: beginning with passengers requiring special assistance and first-class travelers."
        }
    ]'::jsonb,
    'published',
    'Hoàng Thị Mai',
    'mai.ht@gmail.com',
    CURRENT_TIMESTAMP - INTERVAL '4 days',
    CURRENT_TIMESTAMP - INTERVAL '4 days'
),
(
    'Ordering at a Cafe',
    'Hội thoại thường ngày gọi đồ uống và đồ ngọt tại quầy cafe.',
    'A2',
    'Đời sống',
    'CONVERSATION',
    'UK Accent',
    30,
    '00:30',
    '',
    '',
    'Barista: Good morning! Welcome to Central Cafe. What can I get for you today?
Customer: Hi, could I please have an iced caramel macchiato with oat milk?
Barista: Sure thing! Would you like a freshly baked croissant or chocolate muffin with that?
Customer: Just the coffee for today, thanks! Could I also have a receipt?
Barista: Absolutely, here is your receipt and number seven. Your drink will be ready at the counter.',
    '[
        {"startMs": 0, "endMs": 4000, "text": "Good morning! Welcome to Central Cafe. What can I get for you today?", "textVi": "Chào buổi sáng! Chào mừng quý khách đến Central Cafe. Tôi có thể lấy gì cho bạn hôm nay?", "speaker": "Barista"},
        {"startMs": 4500, "endMs": 9500, "text": "Hi, could I please have an iced caramel macchiato with oat milk?", "textVi": "Xin chào, cho tôi một ly caramel macchiato đá với sữa yến mạch được không?", "speaker": "Customer"},
        {"startMs": 10000, "endMs": 15000, "text": "Sure thing! Would you like a freshly baked croissant or chocolate muffin with that?", "textVi": "Chắc chắn rồi! Quý khách có muốn dùng kèm bánh sừng bò mới nướng hay bánh muffin sô-cô-la không?", "speaker": "Barista"},
        {"startMs": 15500, "endMs": 19500, "text": "Just the coffee for today, thanks! Could I also have a receipt?", "textVi": "Hôm nay tôi chỉ uống cà phê thôi, cảm ơn! Cho tôi xin hóa đơn được không?", "speaker": "Customer"},
        {"startMs": 20000, "endMs": 25000, "text": "Absolutely, here is your receipt and number seven. Your drink will be ready at the counter.", "textVi": "Dạ được, đây là hóa đơn và thẻ số 7 của bạn. Đồ uống sẽ có tại quầy nhé.", "speaker": "Barista"}
    ]'::jsonb,
    '{"mode": "dialogue", "speaker1Name": "Barista", "speaker1Gender": "female", "speaker1Persona": "female-warm", "speaker1Pitch": 1.15, "speaker1Rate": 0.95, "speaker2Name": "Customer", "speaker2Gender": "male", "speaker2Persona": "male-standard", "speaker2Pitch": 0.98, "speaker2Rate": 0.96}'::jsonb,
    '[
        {
            "id": "q1",
            "question": "What type of milk did the customer request?",
            "options": ["Whole milk", "Almond milk", "Oat milk", "Soy milk"],
            "correctIndex": 2,
            "explanation": "Khách hàng nói: iced caramel macchiato with oat milk."
        }
    ]'::jsonb,
    'published',
    'Hệ thống SmartEnglish',
    'system@smartenglish.vn',
    CURRENT_TIMESTAMP - INTERVAL '5 days',
    CURRENT_TIMESTAMP - INTERVAL '5 days'
);
