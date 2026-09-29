-- V15: Tạo bảng quản lý học liệu sinh bởi AI (AI Content Studio)
CREATE TABLE IF NOT EXISTS content.ai_contents (
    id VARCHAR(50) PRIMARY KEY,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(300) NOT NULL,
    content TEXT,
    definition TEXT,
    level VARCHAR(10) NOT NULL DEFAULT 'B2',
    questions JSONB DEFAULT '[]'::jsonb,
    gemini_prompt TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW',
    rejection_reason TEXT,
    confidence_score INTEGER DEFAULT 95,
    created_by VARCHAR(100),
    approved_by VARCHAR(100),
    approved_at TIMESTAMP WITH TIME ZONE,
    deleted_by VARCHAR(100),
    deleted_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_contents_status ON content.ai_contents(status);
CREATE INDEX IF NOT EXISTS idx_ai_contents_type ON content.ai_contents(type);
CREATE INDEX IF NOT EXISTS idx_ai_contents_created_by ON content.ai_contents(created_by);
CREATE INDEX IF NOT EXISTS idx_ai_contents_deleted_at ON content.ai_contents(deleted_at);

-- Seed dữ liệu mẫu phong phú ban đầu
INSERT INTO content.ai_contents (
    id, type, title, content, definition, level, questions, gemini_prompt, status, confidence_score, created_by, created_at, updated_at
) VALUES 
(
    'AIC-001',
    'reading',
    'The Impact of Renewable Energy on Global Economics',
    'Renewable energy sources such as wind, solar, and hydroelectric power have experienced unprecedented growth over the last decade. As technological advances drive down installation and production costs, clean energy has transitioned from an idealistic environmental goal into a viable economic alternative to fossil fuels. Many developing economies are now bypassing traditional coal-fired power plants in favor of decentralized solar grids, creating thousands of local jobs while substantially reducing greenhouse gas emissions.',
    'Renewable energy sources such as wind, solar, and hydroelectric power have experienced unprecedented growth over the last decade...',
    'B2',
    '[
        {
            "id": "q1",
            "questionText": "What has transformed clean energy into a viable economic alternative?",
            "options": ["Government subsidies only", "Technological advances driving down costs", "The depletion of all fossil fuels", "International climate agreements"],
            "correctAnswer": "B",
            "explanationVi": "Đoạn văn nêu rõ: As technological advances drive down installation and production costs, clean energy has transitioned into a viable economic alternative."
        },
        {
            "id": "q2",
            "questionText": "How are developing economies adopting renewable energy?",
            "options": ["By shutting down all local factories", "By relying on foreign coal imports", "By adopting decentralized solar grids", "By focusing solely on nuclear energy"],
            "correctAnswer": "C",
            "explanationVi": "Đoạn văn chỉ rõ: Many developing economies are now bypassing traditional coal-fired power plants in favor of decentralized solar grids."
        }
    ]'::jsonb,
    'Soạn bài đọc chủ đề Renewable Energy trình độ B2 kèm 2 câu hỏi trắc nghiệm',
    'PENDING_REVIEW',
    96,
    'Admin',
    CURRENT_TIMESTAMP - INTERVAL '2 hours',
    CURRENT_TIMESTAMP - INTERVAL '2 hours'
),
(
    'AIC-002',
    'quiz',
    'Advanced English Collocations in Corporate Communication',
    'Bộ câu hỏi trắc nghiệm kiểm tra khả năng phối hợp từ (Collocations) trong môi trường công sở quốc tế.',
    'Bộ câu hỏi trắc nghiệm kiểm tra khả năng phối hợp từ (Collocations) trong môi trường công sở quốc tế.',
    'C1',
    '[
        {
            "id": "q1",
            "questionText": "The executive committee decided to _______ a conclusion after examining the quarterly financial report.",
            "options": ["reach", "achieve", "gain", "attain"],
            "correctAnswer": "A",
            "explanationVi": "Cụm cố định (Collocation) thông dụng là ''reach a conclusion'' mang nghĩa đi đến kết luận."
        },
        {
            "id": "q2",
            "questionText": "Our legal team was asked to draw _______ a comprehensive nondisclosure agreement.",
            "options": ["out", "up", "on", "down"],
            "correctAnswer": "B",
            "explanationVi": "Phrasal verb ''draw up a contract/agreement'' có nghĩa là soạn thảo văn bản pháp lý."
        }
    ]'::jsonb,
    'Tạo bài trắc nghiệm về Business Collocations C1',
    'APPROVED',
    94,
    'Admin',
    CURRENT_TIMESTAMP - INTERVAL '1 day',
    CURRENT_TIMESTAMP - INTERVAL '1 day'
),
(
    'AIC-003',
    'toeic_part_5',
    'TOEIC Part 5: Contract Terms & Office Policies',
    'Dạng bài điền từ vào câu (Incomplete Sentences) chuẩn cấu trúc bài thi TOEIC ETS.',
    'Dạng bài điền từ vào câu (Incomplete Sentences) chuẩn cấu trúc bài thi TOEIC ETS.',
    'B2',
    '[
        {
            "id": "q1",
            "questionText": "All employees are required to submit their expense reports _______ the end of each fiscal month.",
            "options": ["prior to", "except", "along", "ahead"],
            "correctAnswer": "A",
            "explanationVi": "''prior to'' = before (trước thời điểm), mang nghĩa nộp báo cáo chi tiêu trước ngày cuối tháng."
        },
        {
            "id": "q2",
            "questionText": "The newly appointed marketing director has implemented several _______ strategies to boost brand awareness.",
            "options": ["innovate", "innovator", "innovative", "innovatively"],
            "correctAnswer": "C",
            "explanationVi": "Vị trí trước danh từ ''strategies'' cần một tính từ ''innovative'' để bổ nghĩa."
        }
    ]'::jsonb,
    'Soạn bài thi TOEIC Part 5 chủ đề Office Policies',
    'PENDING_REVIEW',
    92,
    'Admin',
    CURRENT_TIMESTAMP - INTERVAL '3 hours',
    CURRENT_TIMESTAMP - INTERVAL '3 hours'
)
ON CONFLICT (id) DO NOTHING;
