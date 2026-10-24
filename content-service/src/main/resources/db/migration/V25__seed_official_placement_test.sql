-- =============================================================================
-- V25: Cập nhật / Seed bài thi Placement Test chính thức cho content-service
-- Phục vụ: Onboarding và chẩn đoán năng lực 4 kỹ năng (Vocabulary, Grammar, Reading, Listening)
-- =============================================================================

-- Xóa dữ liệu placement cũ (nếu có) để đảm bảo đúng 1 bài thi placement test chuẩn duy nhất
DELETE FROM content.exams WHERE category = 'PLACEMENT';

INSERT INTO content.exams (
    title,
    description,
    category,
    cefr_level,
    duration_minutes,
    total_questions,
    passing_score,
    xp_reward,
    sections,
    questions,
    status,
    author_name,
    author_email,
    created_at,
    updated_at
) VALUES (
    'Bài Kiểm Tra Năng Lực Đầu Vào (Official Placement Test)',
    'Bài kiểm tra chẩn đoán trình độ CEFR toàn diện gồm 15 câu hỏi đánh giá 4 kỹ năng: Từ vựng (Vocabulary), Ngữ pháp (Grammar), Đọc hiểu (Reading) và Nghe hiểu (Listening).',
    'PLACEMENT',
    'B1',
    20,
    15,
    60.0,
    80,
    '[
        {"id": 1, "sectionName": "VOCABULARY", "partNumber": 1, "title": "Phần 1: Từ vựng học thuật & thông dụng", "instructions": "Chọn từ hoặc cụm từ phù hợp nhất để hoàn thành câu.", "questionCount": 4},
        {"id": 2, "sectionName": "GRAMMAR", "partNumber": 2, "title": "Phần 2: Ngữ pháp cốt lõi & cấu trúc câu", "instructions": "Chọn phương án đúng nhất theo quy tắc ngữ pháp tiếng Anh.", "questionCount": 4},
        {"id": 3, "sectionName": "READING", "partNumber": 3, "title": "Phần 3: Đọc hiểu văn bản ngắn", "instructions": "Đọc đoạn văn ngắn và chọn câu trả lời chính xác nhất.", "questionCount": 4},
        {"id": 4, "sectionName": "LISTENING", "partNumber": 4, "title": "Phần 4: Nghe hiểu hội thoại & thông báo", "instructions": "Xem ngữ cảnh hội thoại/thông báo và chọn phương án đúng nhất.", "questionCount": 3}
    ]'::JSONB,
    '[
        {
            "id": 1,
            "questionNumber": 1,
            "part": 1,
            "skill": "vocabulary",
            "category": "vocabulary",
            "questionText": "Choose the word that best completes the sentence: \"She has an _____ knowledge of international economics.\"",
            "options": [
                {"id": "A", "text": "extensive"},
                {"id": "B", "text": "extension"},
                {"id": "C", "text": "extending"},
                {"id": "D", "text": "extensively"}
            ],
            "correctAnswer": "A",
            "explanation": "Cụm danh từ \"an extensive knowledge\" mang nghĩa kiến thức sâu rộng, bao quát.",
            "point": 6.67
        },
        {
            "id": 2,
            "questionNumber": 2,
            "part": 1,
            "skill": "vocabulary",
            "category": "vocabulary",
            "questionText": "Select the closest synonym for the word \"accomplish\":",
            "options": [
                {"id": "A", "text": "achieve"},
                {"id": "B", "text": "abandon"},
                {"id": "C", "text": "delay"},
                {"id": "D", "text": "hesitate"}
            ],
            "correctAnswer": "A",
            "explanation": "\"Accomplish\" đồng nghĩa với \"achieve\" (đạt được, hoàn thành mục tiêu).",
            "point": 6.67
        },
        {
            "id": 3,
            "questionNumber": 3,
            "part": 1,
            "skill": "vocabulary",
            "category": "vocabulary",
            "questionText": "Which term describes the process of formal business negotiation to reach agreement on prices or terms?",
            "options": [
                {"id": "A", "text": "Bargaining"},
                {"id": "B", "text": "Dictation"},
                {"id": "C", "text": "Isolation"},
                {"id": "D", "text": "Hesitation"}
            ],
            "correctAnswer": "A",
            "explanation": "\"Bargaining\" là sự thương lượng, mặc cả hoặc đàm phán hợp đồng trong kinh doanh.",
            "point": 6.67
        },
        {
            "id": 4,
            "questionNumber": 4,
            "part": 1,
            "skill": "vocabulary",
            "category": "vocabulary",
            "questionText": "Select the antonym for the adjective \"resilient\":",
            "options": [
                {"id": "A", "text": "fragile"},
                {"id": "B", "text": "strong"},
                {"id": "C", "text": "flexible"},
                {"id": "D", "text": "adaptable"}
            ],
            "correctAnswer": "A",
            "explanation": "\"Resilient\" là kiên cường, dẻo dai. Trái nghĩa là \"fragile\" (dễ vỡ, mỏng manh).",
            "point": 6.67
        },
        {
            "id": 5,
            "questionNumber": 5,
            "part": 2,
            "skill": "grammar",
            "category": "grammar",
            "questionText": "If I _____ more free time yesterday, I would have attended the industry seminar.",
            "options": [
                {"id": "A", "text": "had had"},
                {"id": "B", "text": "had"},
                {"id": "C", "text": "have had"},
                {"id": "D", "text": "would have"}
            ],
            "correctAnswer": "A",
            "explanation": "Câu điều kiện loại 3 (không có thật trong quá khứ): If + S + had + PII, S + would have + PII.",
            "point": 6.67
        },
        {
            "id": 6,
            "questionNumber": 6,
            "part": 2,
            "skill": "grammar",
            "category": "grammar",
            "questionText": "By the time the director arrived at the meeting, the project team _____ the presentation.",
            "options": [
                {"id": "A", "text": "had already finished"},
                {"id": "B", "text": "already finished"},
                {"id": "C", "text": "has finished"},
                {"id": "D", "text": "will finish"}
            ],
            "correctAnswer": "A",
            "explanation": "\"By the time + S + V-past, S + had + PII\": Diễn tả hành động hoàn thành trước một thời điểm trong quá khứ.",
            "point": 6.67
        },
        {
            "id": 7,
            "questionNumber": 7,
            "part": 2,
            "skill": "grammar",
            "category": "grammar",
            "questionText": "The seminar was postponed _____ the keynote speaker fell ill unexpectedly.",
            "options": [
                {"id": "A", "text": "because"},
                {"id": "B", "text": "because of"},
                {"id": "C", "text": "owing to"},
                {"id": "D", "text": "despite"}
            ],
            "correctAnswer": "A",
            "explanation": "Theo sau là một mệnh đề hoàn chỉnh (S + V) nên dùng liên từ \"because\".",
            "point": 6.67
        },
        {
            "id": 8,
            "questionNumber": 8,
            "part": 2,
            "skill": "grammar",
            "category": "grammar",
            "questionText": "She suggested _____ the marketing campaign before the end of the second quarter.",
            "options": [
                {"id": "A", "text": "launching"},
                {"id": "B", "text": "to launch"},
                {"id": "C", "text": "launched"},
                {"id": "D", "text": "launch"}
            ],
            "correctAnswer": "A",
            "explanation": "Cấu trúc \"suggest + V-ing\": Đề xuất cùng thực hiện một hành động.",
            "point": 6.67
        },
        {
            "id": 9,
            "questionNumber": 9,
            "part": 3,
            "skill": "reading",
            "category": "reading",
            "passageText": "Renewable energy adoption has surged by 35% in Northern Europe over the past two years, largely driven by innovative wind farm subsidies and offshore engineering breakthroughs.",
            "questionText": "Reading excerpt: What is the main idea suggested by the passage?",
            "options": [
                {"id": "A", "text": "Clean energy is growing rapidly due to policy support and technology"},
                {"id": "B", "text": "Fossil fuels are still the primary investment sector"},
                {"id": "C", "text": "Wind farms in Northern Europe have been discontinued"},
                {"id": "D", "text": "Energy consumption in Northern Europe has declined by 35%"}
            ],
            "correctAnswer": "A",
            "explanation": "Đoạn văn nêu rõ việc ứng dụng năng lượng tái tạo tăng 35% nhờ trợ cấp điện gió và tiến bộ kỹ thuật.",
            "point": 6.67
        },
        {
            "id": 10,
            "questionNumber": 10,
            "part": 3,
            "skill": "reading",
            "category": "reading",
            "passageText": "Artificial Intelligence simplifies routine data processing tasks, enabling human analysts to focus on higher-level strategic decision making and empathetic client relationships.",
            "questionText": "According to the excerpt, how does Artificial Intelligence assist analysts?",
            "options": [
                {"id": "A", "text": "It automates repetitive data work so they can focus on strategic tasks"},
                {"id": "B", "text": "It replaces all human decision-making in the company"},
                {"id": "C", "text": "It eliminates the need for empathetic client communication"},
                {"id": "D", "text": "It complicates data processing workflows"}
            ],
            "correctAnswer": "A",
            "explanation": "AI đơn giản hóa việc xử lý dữ liệu định kỳ giúp chuyên viên tập trung vào quyết định chiến lược.",
            "point": 6.67
        },
        {
            "id": 11,
            "questionNumber": 11,
            "part": 3,
            "skill": "reading",
            "category": "reading",
            "passageText": "The company''s flex-work policy requires all department heads to coordinate core communication hours between 10:00 AM and 3:00 PM to ensure seamless collaboration across time zones.",
            "questionText": "What does the policy mandate during 10:00 AM to 3:00 PM?",
            "options": [
                {"id": "A", "text": "Core communication hours for collaborative work"},
                {"id": "B", "text": "Mandatory in-person meetings for all staff"},
                {"id": "C", "text": "Complete silence and no email responses"},
                {"id": "D", "text": "Lunch breaks for department heads only"}
            ],
            "correctAnswer": "A",
            "explanation": "Chính sách yêu cầu khung giờ cốt lõi từ 10:00 đến 15:00 để đảm bảo giao tiếp liền mạch giữa các múi giờ.",
            "point": 6.67
        },
        {
            "id": 12,
            "questionNumber": 12,
            "part": 3,
            "skill": "reading",
            "category": "reading",
            "passageText": "Quarterly audit reports must be verified by independent certified public accountants before public disclosure to maintain investor trust and comply with federal regulations.",
            "questionText": "Why must quarterly audit reports be verified by independent accountants?",
            "options": [
                {"id": "A", "text": "To maintain investor trust and ensure regulatory compliance"},
                {"id": "B", "text": "To increase internal company operating expenses"},
                {"id": "C", "text": "To delay public disclosure until next year"},
                {"id": "D", "text": "To avoid paying quarterly dividends"}
            ],
            "correctAnswer": "A",
            "explanation": "Việc kiểm toán độc lập nhằm duy trì niềm tin nhà đầu tư và tuân thủ quy định pháp luật.",
            "point": 6.67
        },
        {
            "id": 13,
            "questionNumber": 13,
            "part": 4,
            "skill": "listening",
            "category": "listening",
            "audioScript": "Attention passengers on flight VN-248 to Singapore: Departure has been delayed to 4:30 PM due to severe fog at the destination airport.",
            "questionText": "Listening announcement: What is the primary cause of the flight departure delay?",
            "options": [
                {"id": "A", "text": "Adverse weather conditions (severe fog)"},
                {"id": "B", "text": "Aircraft mechanical and engine issues"},
                {"id": "C", "text": "Air traffic controller strikes"},
                {"id": "D", "text": "Cabin crew member shortage"}
            ],
            "correctAnswer": "A",
            "explanation": "Thông báo nêu lý do: \"due to severe fog at the destination airport\" (sương mù dày đặc).",
            "point": 6.67
        },
        {
            "id": 14,
            "questionNumber": 14,
            "part": 4,
            "skill": "listening",
            "category": "listening",
            "audioScript": "Please remember to submit your quarterly department expense receipts to the finance desk by Friday at 5:00 PM.",
            "questionText": "Listening announcement: When is the exact deadline to submit the expense receipts?",
            "options": [
                {"id": "A", "text": "Friday afternoon by 5:00 PM"},
                {"id": "B", "text": "Monday morning by 9:00 AM"},
                {"id": "C", "text": "Wednesday noon"},
                {"id": "D", "text": "At the end of next month"}
            ],
            "correctAnswer": "A",
            "explanation": "Thông báo yêu cầu: \"by Friday at 5:00 PM\" (chiều thứ Sáu trước 17:00).",
            "point": 6.67
        },
        {
            "id": 15,
            "questionNumber": 15,
            "part": 4,
            "skill": "listening",
            "category": "listening",
            "audioScript": "Man: Did you get a chance to review the revised vendor contract? Woman: Yes, the payment schedule is acceptable, but section four on warranty needs a minor adjustment before we sign.",
            "questionText": "Listening dialogue: What needs to be adjusted before signing the vendor contract?",
            "options": [
                {"id": "A", "text": "The warranty terms in section four"},
                {"id": "B", "text": "The overall payment schedule"},
                {"id": "C", "text": "The delivery address"},
                {"id": "D", "text": "The vendor contact representative"}
            ],
            "correctAnswer": "A",
            "explanation": "Người phụ nữ nói: \"section four on warranty needs a minor adjustment before we sign\".",
            "point": 6.67
        }
    ]'::JSONB,
    'published',
    'Hội Đồng Chuyên Môn SmartEnglish',
    'academic@smartenglish.vn',
    NOW(),
    NOW()
);
