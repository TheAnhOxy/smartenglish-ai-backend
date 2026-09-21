-- =====================================================================
-- MIGRATION V3: Bổ sung các trường đầy đủ cho kịch bản luyện nói AI (Roleplay Scenarios)
-- Tương thích giao diện Luyện nói & đàm thoại AI thực tế (SEnglish style)
-- =====================================================================

ALTER TABLE ai_practice.roleplay_scenarios
    ADD COLUMN IF NOT EXISTS title_en VARCHAR(200),
    ADD COLUMN IF NOT EXISTS title_vi VARCHAR(200),
    ADD COLUMN IF NOT EXISTS description_en TEXT,
    ADD COLUMN IF NOT EXISTS description_vi TEXT,
    ADD COLUMN IF NOT EXISTS category VARCHAR(50) DEFAULT 'Công việc',
    ADD COLUMN IF NOT EXISTS partner_name VARCHAR(100),
    ADD COLUMN IF NOT EXISTS partner_avatar_url TEXT,
    ADD COLUMN IF NOT EXISTS partner_role VARCHAR(150),
    ADD COLUMN IF NOT EXISTS suggested_keywords TEXT[],
    ADD COLUMN IF NOT EXISTS user_guide_text TEXT,
    ADD COLUMN IF NOT EXISTS default_voice VARCHAR(50) DEFAULT 'us_harper',
    ADD COLUMN IF NOT EXISTS default_speed VARCHAR(20) DEFAULT 'normal',
    ADD COLUMN IF NOT EXISTS allow_auto_end BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS image_url TEXT,
    ADD COLUMN IF NOT EXISTS is_published BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ DEFAULT now();

-- Cập nhật dữ liệu cho các kịch bản cũ
UPDATE ai_practice.roleplay_scenarios
SET title_en = 'Hotel Check-in Procedure',
    title_vi = 'Thủ tục nhận phòng tại khách sạn',
    description_en = 'You have just arrived at the Grand Hotel after a long flight. Mr. David at the front desk is ready to help you complete your check-in and provide room key information.',
    description_vi = 'Bạn vừa đến khách sạn Grand Hotel sau chuyến bay dài. Nhân viên lễ tân David sẽ hỗ trợ bạn làm thủ tục nhận phòng và cung cấp thông tin phòng.',
    category = 'Du lịch',
    partner_name = 'David',
    partner_role = 'Hotel Receptionist at Grand Hotel',
    partner_avatar_url = 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150&auto=format&fit=crop&q=80',
    suggested_keywords = ARRAY['I have a reservation', 'Check in', 'Passport', 'Key card'],
    user_guide_text = 'Lắng nghe nhân viên lễ tân, cung cấp tên và mã đặt phòng của bạn.',
    default_voice = 'us_daniel',
    default_speed = 'normal',
    allow_auto_end = TRUE,
    image_url = 'https://images.unsplash.com/photo-1566073771259-6a8506099945?w=600&auto=format&fit=crop&q=80',
    is_published = TRUE
WHERE id = 1;

UPDATE ai_practice.roleplay_scenarios
SET title_en = 'Job Interview: Self Introduction',
    title_vi = 'Phỏng vấn xin việc: Giới thiệu bản thân',
    description_en = 'You are attending an interview for a Software Engineer position. Ms. Sarah, the HR manager, invites you to introduce your background, strengths, and experience.',
    description_vi = 'Bạn đang tham gia buổi phỏng vấn vị trí Kỹ sư phần mềm. Chị Sarah, quản lý nhân sự, mời bạn giới thiệu bản thân, thế mạnh và kinh nghiệm.',
    category = 'Công việc',
    partner_name = 'Sarah',
    partner_role = 'HR Manager at Global Tech Corp',
    partner_avatar_url = 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=150&auto=format&fit=crop&q=80',
    suggested_keywords = ARRAY['Graduated from', 'Experience in', 'Strengths', 'Contribute to'],
    user_guide_text = 'Trình bày ngắn gọn về bản thân, kỹ năng cốt lõi và lý do ứng tuyển.',
    default_voice = 'us_hannah',
    default_speed = 'normal',
    allow_auto_end = TRUE,
    image_url = 'https://images.unsplash.com/photo-1573497019940-1c28c88b4f3e?w=600&auto=format&fit=crop&q=80',
    is_published = TRUE
WHERE id = 2;

-- Thêm kịch bản chuẩn giao diện SEnglish: Greeting a new colleague
INSERT INTO ai_practice.roleplay_scenarios (
    id, title_en, title_vi, description_en, description_vi, category, cefr_level,
    ai_persona, partner_name, partner_role, partner_avatar_url, opening_line,
    suggested_keywords, user_guide_text, system_prompt, default_voice, default_speed,
    allow_auto_end, image_url, is_premium, is_published, created_at, updated_at
) VALUES
(
    3,
    'Greeting a new colleague',
    'Chào hỏi đồng nghiệp mới',
    'Patricia is your new colleague. Today is her first day at the company, and you want to say hello and get to know her. Patricia is friendly and happy to chat.',
    'Patricia là đồng nghiệp mới của bạn. Hôm nay là ngày đầu tiên cô ấy đến công ty, và bạn muốn chào hỏi, làm quen với cô ấy. Patricia rất thân thiện và vui vẻ trò chuyện.',
    'Giao tiếp',
    'A1',
    'Patricia',
    'Patricia',
    'A new colleague at your company who just started today',
    'https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150&auto=format&fit=crop&q=80',
    'Hi there! I just started working here today. It is nice to meet you! What is your name?',
    ARRAY['Nice to meet you', 'My name is', 'Welcome to the team', 'Which department'],
    'Lắng nghe, sau đó nhấn vào micro để trả lời. Hãy thử dùng các từ gợi ý để cuộc hội thoại trôi chảy tự nhiên.',
    'You are Patricia, a friendly new colleague on your first day at the company. Speak in simple, clear A1-A2 English. Be warm, enthusiastic, and ask easy follow-up questions. Keep each response under 2-3 sentences.',
    'us_harper',
    'normal',
    TRUE,
    'https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=600&auto=format&fit=crop&q=80',
    FALSE,
    TRUE,
    NOW(),
    NOW()
),
(
    4,
    'Ordering at a Cozy Coffee Shop',
    'Gọi đồ uống tại quán cà phê',
    'You are visiting a cozy cafe in downtown Seattle. The friendly barista, Alex, is ready to take your order and recommend special seasonal drinks.',
    'Bạn đang ghé thăm một quán cà phê ấm cúng ở trung tâm Seattle. Nhân viên pha chế Alex thân thiện sẵn sàng nhận order và gợi ý các món đồ uống đặc biệt theo mùa.',
    'Đời sống',
    'A2',
    'Alex the Barista',
    'Alex',
    'Lead Barista at Green Brew Cafe',
    'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150&auto=format&fit=crop&q=80',
    'Good morning! Welcome to Green Brew. What can I get started for you today?',
    ARRAY['I would like to have', 'A cup of latte', 'How much is it', 'To go please'],
    'Nêu món đồ uống bạn muốn chọn, kích cỡ ly và yêu cầu ít đường/đá.',
    'You are Alex, a helpful and cheerful barista. Greet the customer warmly, ask about their drink preference, milk options, and whether it is for dine-in or takeaway. Keep responses short and conversational.',
    'us_peter',
    'normal',
    TRUE,
    'https://images.unsplash.com/photo-1501339847302-ac426a4a7cbb?w=600&auto=format&fit=crop&q=80',
    FALSE,
    TRUE,
    NOW(),
    NOW()
)
ON CONFLICT (id) DO UPDATE SET
    title_en = EXCLUDED.title_en,
    title_vi = EXCLUDED.title_vi,
    description_en = EXCLUDED.description_en,
    description_vi = EXCLUDED.description_vi,
    category = EXCLUDED.category,
    cefr_level = EXCLUDED.cefr_level,
    ai_persona = EXCLUDED.ai_persona,
    partner_name = EXCLUDED.partner_name,
    partner_role = EXCLUDED.partner_role,
    partner_avatar_url = EXCLUDED.partner_avatar_url,
    opening_line = EXCLUDED.opening_line,
    suggested_keywords = EXCLUDED.suggested_keywords,
    user_guide_text = EXCLUDED.user_guide_text,
    system_prompt = EXCLUDED.system_prompt,
    default_voice = EXCLUDED.default_voice,
    default_speed = EXCLUDED.default_speed,
    allow_auto_end = EXCLUDED.allow_auto_end,
    image_url = EXCLUDED.image_url,
    is_premium = EXCLUDED.is_premium,
    is_published = EXCLUDED.is_published,
    updated_at = NOW();

SELECT setval('ai_practice.roleplay_scenarios_id_seq', (SELECT COALESCE(MAX(id), 1) FROM ai_practice.roleplay_scenarios));
