-- =============================================================================
-- V18: Tạo bảng exams và seed dữ liệu mẫu cho ngân hàng bài thi / kiểm tra
-- Mục đích: Quản lý Đề thi Full TOEIC 200 câu, Mini Test, Placement Test, Quick Quiz
-- =============================================================================

-- 1. Tạo bảng exams trong schema content
CREATE TABLE IF NOT EXISTS content.exams (
    id               BIGSERIAL PRIMARY KEY,
    title            VARCHAR(300) NOT NULL,
    description      TEXT,
    category         VARCHAR(50)  NOT NULL DEFAULT 'GENERAL',
    cefr_level       VARCHAR(10)  NOT NULL DEFAULT 'B1',
    duration_minutes INTEGER      NOT NULL DEFAULT 45,
    total_questions  INTEGER      NOT NULL DEFAULT 0,
    passing_score    NUMERIC(5, 2) DEFAULT 0,
    xp_reward        INTEGER      NOT NULL DEFAULT 50,
    sections         JSONB        DEFAULT '[]'::JSONB,
    questions        JSONB        DEFAULT '[]'::JSONB,
    status           VARCHAR(20)  NOT NULL DEFAULT 'published',
    created_by       BIGINT,
    author_name      VARCHAR(200),
    author_email     VARCHAR(200),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ,
    deleted_at       TIMESTAMPTZ
);

-- 2. Tạo indexes tối ưu tìm kiếm và lọc
CREATE INDEX IF NOT EXISTS idx_exams_category ON content.exams(category);
CREATE INDEX IF NOT EXISTS idx_exams_cefr_level ON content.exams(cefr_level);
CREATE INDEX IF NOT EXISTS idx_exams_status ON content.exams(status);
CREATE INDEX IF NOT EXISTS idx_exams_deleted_at ON content.exams(deleted_at);
CREATE INDEX IF NOT EXISTS idx_exams_created_at ON content.exams(created_at DESC);

-- 3. Seed dữ liệu mẫu đa dạng cho bài thi / kiểm tra
INSERT INTO content.exams
    (title, description, category, cefr_level, duration_minutes, total_questions, passing_score, xp_reward, sections, questions, status, author_name, author_email)
VALUES
(
    'ETS TOEIC 2024 Practice Test 1 (Mini Test)',
    'Đề thi thử TOEIC rút gọn 30 câu hỏi chọn lọc bao gồm cả Listening (Part 1, 2, 3) và Reading (Part 5, 7) sát với format đề thi thật.',
    'TOEIC_MINI',
    'B2',
    45,
    5,
    550,
    100,
    '[
        {"id": 1, "sectionName": "LISTENING", "partNumber": 1, "title": "Part 1: Photographs", "instructions": "Listen and select the best statement describing the photograph."},
        {"id": 2, "sectionName": "LISTENING", "partNumber": 2, "title": "Part 2: Question-Response", "instructions": "Listen to the question and select the most appropriate response."},
        {"id": 3, "sectionName": "READING", "partNumber": 5, "title": "Part 5: Incomplete Sentences", "instructions": "Choose the best word or phrase to complete each sentence."}
    ]'::JSONB,
    '[
        {
            "id": 1,
            "part": 1,
            "questionNumber": 1,
            "questionText": "Look at the photograph and choose the statement that best describes what you see.",
            "imageUrl": "https://images.unsplash.com/photo-1531403009284-440f080d1e12?w=800&auto=format&fit=crop&q=80",
            "audioUrl": "https://actions.google.com/sounds/v1/ambiences/office_environment.ogg",
            "options": [
                {"id": "A", "text": "They are shaking hands in a conference room."},
                {"id": "B", "text": "They are working collaboratively around a computer screen."},
                {"id": "C", "text": "They are packing office supplies into boxes."},
                {"id": "D", "text": "They are leaving the building through the main entrance."}
            ],
            "correctAnswer": "B",
            "explanation": "Trong bức ảnh, các đồng nghiệp đang cùng nhau trao đổi và nhìn vào màn hình máy tính làm việc.",
            "point": 10.0
        },
        {
            "id": 2,
            "part": 2,
            "questionNumber": 2,
            "questionText": "Where should I submit the quarterly expense report?",
            "audioUrl": "https://actions.google.com/sounds/v1/speech/greeting.ogg",
            "options": [
                {"id": "A", "text": "Send it directly to Mr. Thompson in Accounting."},
                {"id": "B", "text": "Yes, it was quite expensive."},
                {"id": "C", "text": "At about three o''clock yesterday."}
            ],
            "correctAnswer": "A",
            "explanation": "Câu hỏi hỏi vị trí/nơi gửi (\"Where\"), câu trả lời phù hợp nhất là gửi đến ông Thompson ở phòng kế toán.",
            "point": 10.0
        },
        {
            "id": 3,
            "part": 5,
            "questionNumber": 3,
            "questionText": "All employees are expected to arrive _______ for the annual general meeting tomorrow morning.",
            "options": [
                {"id": "A", "text": "prompt"},
                {"id": "B", "text": "promptly"},
                {"id": "C", "text": "promptness"},
                {"id": "D", "text": "prompted"}
            ],
            "correctAnswer": "B",
            "explanation": "Đứng sau động từ nội \"arrive\" cần một phó từ (adverb) để bổ nghĩa -> chọn \"promptly\" (đúng giờ).",
            "point": 10.0
        },
        {
            "id": 4,
            "part": 5,
            "questionNumber": 4,
            "questionText": "The marketing department will release the new advertising campaign once the budget has been _______ approved.",
            "options": [
                {"id": "A", "text": "official"},
                {"id": "B", "text": "officially"},
                {"id": "C", "text": "officialize"},
                {"id": "D", "text": "officials"}
            ],
            "correctAnswer": "B",
            "explanation": "Vị trí nằm giữa trợ động từ \"has been\" và quá khứ phân từ \"approved\" cần phó từ (adverb) -> \"officially\" (một cách chính thức).",
            "point": 10.0
        },
        {
            "id": 5,
            "part": 5,
            "questionNumber": 5,
            "questionText": "Due to unforeseen inclement weather, the outdoor company picnic has been _______ until next Saturday.",
            "options": [
                {"id": "A", "text": "postponed"},
                {"id": "B", "text": "decided"},
                {"id": "C", "text": "reminded"},
                {"id": "D", "text": "attended"}
            ],
            "correctAnswer": "A",
            "explanation": "\"Postpone until next Saturday\" nghĩa là hoãn lại cho đến thứ Bảy tuần tới do thời tiết xấu.",
            "point": 10.0
        }
    ]'::JSONB,
    'published',
    'Quản trị viên Hệ thống',
    'admin@smartenglish.vn'
),
(
    'Bài Kiểm Tra Đánh Giá Năng Lực Đầu Vào (Placement Test B1-B2)',
    'Bài test toàn diện 20 câu hỏi đánh giá trình độ Ngữ pháp, Từ vựng, Đọc hiểu và Kỹ năng phân tích câu theo khung tham chiếu Châu Âu CEFR.',
    'PLACEMENT',
    'B1',
    30,
    4,
    70,
    60,
    '[
        {"id": 1, "sectionName": "GRAMMAR", "partNumber": 1, "title": "Phần 1: Ngữ pháp cốt lõi", "instructions": "Chọn đáp án đúng nhất để hoàn thành câu."},
        {"id": 2, "sectionName": "VOCABULARY", "partNumber": 2, "title": "Phần 2: Từ vựng học thuật", "instructions": "Chọn từ có nghĩa tương đương hoặc phù hợp với ngữ cảnh."}
    ]'::JSONB,
    '[
        {
            "id": 1,
            "part": 1,
            "questionNumber": 1,
            "questionText": "If she _______ more time, she would take up learning a new language like French or German.",
            "options": [
                {"id": "A", "text": "has"},
                {"id": "B", "text": "had"},
                {"id": "C", "text": "would have"},
                {"id": "D", "text": "had had"}
            ],
            "correctAnswer": "B",
            "explanation": "Câu điều kiện loại 2 (diễn tả điều không có thật ở hiện tại): Mệnh đề If dùng thì Quá khứ đơn (had), mệnh đề chính dùng would + V-inf.",
            "point": 25.0
        },
        {
            "id": 2,
            "part": 1,
            "questionNumber": 2,
            "questionText": "By the time the guests arrived at the banquet hall, the catering staff _______ setting up the buffet.",
            "options": [
                {"id": "A", "text": "already finished"},
                {"id": "B", "text": "had already finished"},
                {"id": "C", "text": "have already finished"},
                {"id": "D", "text": "will have finished"}
            ],
            "correctAnswer": "B",
            "explanation": "Cấu trúc \"By the time + S + V-ed, S + had + PII\": Hành động chuẩn bị tiệc hoàn thành trước thời điểm khách đến.",
            "point": 25.0
        },
        {
            "id": 3,
            "part": 2,
            "questionNumber": 3,
            "questionText": "The CEO emphasized that innovation is _______ to staying competitive in today''s global market.",
            "options": [
                {"id": "A", "text": "crucial"},
                {"id": "B", "text": "trivial"},
                {"id": "C", "text": "reluctant"},
                {"id": "D", "text": "hostile"}
            ],
            "correctAnswer": "A",
            "explanation": "\"Crucial to / for sth\" mang nghĩa cốt yếu, tối quan trọng để duy trì lợi thế cạnh tranh.",
            "point": 25.0
        },
        {
            "id": 4,
            "part": 2,
            "questionNumber": 4,
            "questionText": "Despite several financial setbacks, the startup managed to _______ and turn a profit in its third year.",
            "options": [
                {"id": "A", "text": "collapse"},
                {"id": "B", "text": "persevere"},
                {"id": "C", "text": "disregard"},
                {"id": "D", "text": "deteriorate"}
            ],
            "correctAnswer": "B",
            "explanation": "\"Persevere\" nghĩa là kiên trì vượt khó. Doanh nghiệp khởi nghiệp đã kiên trì vượt qua khó khăn tài chính để sinh lời.",
            "point": 25.0
        }
    ]'::JSONB,
    'published',
    'Thầy John Smith',
    'teacher.john@smartenglish.com'
),
(
    'English Grammar Mastery Quiz (Tenses & Modal Verbs)',
    'Bài trắc nghiệm nhanh 15 phút tập trung vào các thì thông dụng và động từ khuyết thiếu nâng cao.',
    'GRAMMAR',
    'A2',
    15,
    3,
    80,
    30,
    '[
        {"id": 1, "sectionName": "GRAMMAR", "partNumber": 1, "title": "Kiểm tra ngữ pháp", "instructions": "Chọn đáp án đúng nhất."}
    ]'::JSONB,
    '[
        {
            "id": 1,
            "part": 1,
            "questionNumber": 1,
            "questionText": "You _______ wear a helmet when riding a motorbike. It is strictly required by traffic law.",
            "options": [
                {"id": "A", "text": "must"},
                {"id": "B", "text": "might"},
                {"id": "C", "text": "could"},
                {"id": "D", "text": "should"}
            ],
            "correctAnswer": "A",
            "explanation": "\"Must\" dùng để diễn tả quy định bắt buộc theo luật pháp.",
            "point": 33.33
        },
        {
            "id": 2,
            "part": 1,
            "questionNumber": 2,
            "questionText": "Look at those dark clouds! It _______ rain very soon.",
            "options": [
                {"id": "A", "text": "is going to"},
                {"id": "B", "text": "will have"},
                {"id": "C", "text": "rains"},
                {"id": "D", "text": "was raining"}
            ],
            "correctAnswer": "A",
            "explanation": "\"Be going to\" dùng để dự đoán tương lai dựa trên bằng chứng hiện tại (nhìn thấy mây đen).",
            "point": 33.33
        },
        {
            "id": 3,
            "part": 1,
            "questionNumber": 3,
            "questionText": "She _______ in this company for over five years before she decided to start her own business.",
            "options": [
                {"id": "A", "text": "has worked"},
                {"id": "B", "text": "had worked"},
                {"id": "C", "text": "works"},
                {"id": "D", "text": "is working"}
            ],
            "correctAnswer": "B",
            "explanation": "Hành động làm việc đã kéo dài và kết thúc trước một hành động khác trong quá khứ (\"before she decided\") -> Quá khứ hoàn thành (had worked).",
            "point": 33.34
        }
    ]'::JSONB,
    'published',
    'Quản trị viên Hệ thống',
    'admin@smartenglish.vn'
),
(
    'Full TOEIC 200 Questions Simulation Test 2024',
    'Đề thi thử TOEIC chuẩn format quốc tế 200 câu (100 câu Listening + 100 câu Reading) với đồng hồ đếm ngược 120 phút và bảng quy đổi điểm 10-990.',
    'TOEIC_FULL',
    'B2',
    120,
    200,
    500,
    250,
    '[
        {"id": 1, "sectionName": "LISTENING", "partNumber": 1, "title": "Part 1: Photographs (6 questions)", "instructions": "Six photos with 4 choices each."},
        {"id": 2, "sectionName": "LISTENING", "partNumber": 2, "title": "Part 2: Question-Response (25 questions)", "instructions": "25 question-response items."},
        {"id": 3, "sectionName": "LISTENING", "partNumber": 3, "title": "Part 3: Conversations (39 questions)", "instructions": "13 dialogues with 3 questions each."},
        {"id": 4, "sectionName": "LISTENING", "partNumber": 4, "title": "Part 4: Talks (30 questions)", "instructions": "10 talks with 3 questions each."},
        {"id": 5, "sectionName": "READING", "partNumber": 5, "title": "Part 5: Incomplete Sentences (30 questions)", "instructions": "Grammar and vocabulary gap-fill."},
        {"id": 6, "sectionName": "READING", "partNumber": 6, "title": "Part 6: Text Completion (16 questions)", "instructions": "4 texts with 4 questions each."},
        {"id": 7, "sectionName": "READING", "partNumber": 7, "title": "Part 7: Reading Comprehension (54 questions)", "instructions": "Single and multiple passages."}
    ]'::JSONB,
    '[]'::JSONB,
    'draft',
    'Quản trị viên Hệ thống',
    'admin@smartenglish.vn'
);
