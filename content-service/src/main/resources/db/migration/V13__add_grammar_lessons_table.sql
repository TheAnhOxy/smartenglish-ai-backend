-- ─────────────────────────────────────────────────────────────────────────────
-- V13: Tạo bảng grammar_lessons — Ngân hàng bài học ngữ pháp tiếng Anh
--      Hỗ trợ đầy đủ chức năng quản lý học liệu Ngữ pháp (CRUD, duplicate, publish)
-- ─────────────────────────────────────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS content.grammar_lessons (
    id                  BIGSERIAL PRIMARY KEY,

    -- Nội dung cơ bản
    title               VARCHAR(300)    NOT NULL,
    topic               VARCHAR(100)    NOT NULL,   -- Tenses, Modals, Passive Voice, Conditionals, Relative Clauses, etc.
    cefr_level          VARCHAR(5),                 -- A1, A2, B1, B2, C1, C2
    description         TEXT,
    formula             TEXT,                       -- Công thức ngữ pháp (VD: S + have/has + V3/ed)

    -- Dữ liệu có cấu trúc lưu dạng JSONB
    -- key_rules:        ["Quy tắc 1...", "Quy tắc 2..."]
    -- examples:         [{"en": "...", "vi": "..."}, ...]
    -- sample_exercises: [{"question": "...", "options": [...], "correctIndex": 0, "answer": "...", "explanation": "...", "type": "multiple-choice"}]
    key_rules           JSONB,
    examples            JSONB,
    sample_exercises    JSONB,

    -- Thống kê
    exercise_count      INTEGER         DEFAULT 0,

    -- Trạng thái: draft / published
    status              VARCHAR(20)     NOT NULL DEFAULT 'published'
                                        CHECK (status IN ('draft', 'published')),

    -- Tác giả
    created_by          BIGINT,
    author_name         VARCHAR(200),
    author_email        VARCHAR(200),

    -- Timestamps
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ
);

-- Index tăng tốc lọc và tìm kiếm
CREATE INDEX IF NOT EXISTS idx_grammar_lessons_topic
    ON content.grammar_lessons (topic);

CREATE INDEX IF NOT EXISTS idx_grammar_lessons_cefr_level
    ON content.grammar_lessons (cefr_level);

CREATE INDEX IF NOT EXISTS idx_grammar_lessons_status
    ON content.grammar_lessons (status);

CREATE INDEX IF NOT EXISTS idx_grammar_lessons_created_at
    ON content.grammar_lessons (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_grammar_lessons_title_lower
    ON content.grammar_lessons (LOWER(title));

-- ─────────────────────────────────────────────────────────────────────────────
-- SEED DATA: 12 bài học ngữ pháp mẫu chuẩn CEFR và các chủ điểm phổ biến
-- ─────────────────────────────────────────────────────────────────────────────

INSERT INTO content.grammar_lessons (
    title, topic, cefr_level, description, formula, key_rules, examples, sample_exercises, exercise_count, status, author_name, author_email, created_at, updated_at
) VALUES
(
    'Present Perfect vs Past Simple',
    'Tenses',
    'B1',
    'Phân biệt thì Hiện tại hoàn thành (kết quả ở hiện tại, trải nghiệm) và Quá khứ đơn (thời điểm xác định trong quá khứ).',
    'S + have/has + V3/ed vs S + V2/ed',
    '["Present Perfect dùng với: since, for, already, yet, just, ever, never, so far.", "Past Simple dùng với: yesterday, ago, last week/year, in 1999, when I was young.", "Present Perfect nhấn mạnh vào kết quả hoặc trải nghiệm còn liên quan tới hiện tại.", "Past Simple nhấn mạnh hành động đã chấm dứt hoàn toàn trong quá khứ."]'::jsonb,
    '[{"en": "I have lived in Hanoi for 5 years. (Still living there)", "vi": "Tôi đã sống ở Hà Nội được 5 năm (hiện vẫn đang sống)."}, {"en": "I lived in Da Nang for 2 years when I was a student.", "vi": "Tôi từng sống ở Đà Nẵng 2 năm khi còn là sinh viên (nay không còn sống ở đó)."}, {"en": "Have you ever eaten sushi?", "vi": "Bạn đã từng ăn sushi bao giờ chưa?"}]'::jsonb,
    '[{"question": "She ___ (already / finish) her homework.", "options": ["has already finished", "already finished", "is finishing", "finishes"], "correctIndex": 0, "answer": "has already finished", "type": "fill-in", "explanation": "Dùng thì Hiện tại hoàn thành với already."}, {"question": "They ___ (visit) Paris last summer.", "options": ["have visited", "visited", "were visiting", "had visited"], "correctIndex": 1, "answer": "visited", "type": "fill-in", "explanation": "Có mốc thời gian rõ ràng trong quá khứ (last summer)."}, {"question": "I haven''t seen him ___ last Monday.", "options": ["for", "since", "in", "ago"], "correctIndex": 1, "answer": "since", "type": "multiple-choice", "explanation": "Dùng since trước một mốc thời gian."}]'::jsonb,
    3,
    'published',
    'Nguyen Van A',
    'nguyenvana@smartenglish.vn',
    NOW() - INTERVAL '30 days',
    NOW() - INTERVAL '2 days'
),
(
    'Modal Verbs of Deduction',
    'Modals',
    'B2',
    'Sử dụng must, can''t, might, could, may để đưa ra suy đoán logic ở hiện tại và quá khứ.',
    'Must / Can''t / Might + V (Hiện tại) | Must / Can''t + have + V3/ed (Quá khứ)',
    '["Must be / Must have done: Chắc chắn 95-99% là đúng.", "Can''t be / Can''t have done: Chắc chắn là không thể xảy ra.", "Might / May / Could: Có thể xảy ra (khoảng 30-50% chắc chắn)."]'::jsonb,
    '[{"en": "His car is outside, so he must be at home.", "vi": "Xe của anh ấy ở ngoài, chắc chắn anh ấy đang ở nhà."}, {"en": "She can''t be 40! She looks so young.", "vi": "Cô ấy không thể nào 40 tuổi được! Cô ấy trông rất trẻ."}]'::jsonb,
    '[{"question": "The lights are off and no one answers the door. They ___ be out.", "options": ["must", "can''t", "should", "needn''t"], "correctIndex": 0, "answer": "must", "type": "multiple-choice", "explanation": "Dựa vào dấu hiệu đèn tắt và không ai trả lời cửa, chắc chắn họ ra ngoài."}]'::jsonb,
    1,
    'draft',
    'Tran Thi B',
    'tranthib@smartenglish.vn',
    NOW() - INTERVAL '25 days',
    NOW() - INTERVAL '1 days'
),
(
    'Conditional Sentences Type 1 & 2',
    'Conditionals',
    'B1',
    'Câu điều kiện loại 1 (có thật ở tương lai) và loại 2 (giả định trái ngược với hiện tại).',
    'Type 1: If + S + V(s/es), S + will + V | Type 2: If + S + V2/ed (were), S + would + V',
    '["Type 1: Điều kiện có thể xảy ra ở hiện tại hoặc tương lai.", "Type 2: Giả định tình huống không có thật ở hiện tại, to be luôn dùng were cho mọi ngôi."]'::jsonb,
    '[{"en": "If it rains tomorrow, we will stay at home.", "vi": "Nếu ngày mai trời mưa, chúng tôi sẽ ở nhà."}, {"en": "If I were you, I would accept the job offer.", "vi": "Nếu tôi là bạn, tôi sẽ nhận lời mời làm việc đó."}]'::jsonb,
    '[{"question": "If I ___ (have) enough money right now, I would travel around the world.", "options": ["have", "had", "will have", "would have"], "correctIndex": 1, "answer": "had", "type": "fill-in", "explanation": "Câu điều kiện loại 2 giả định hiện tại (right now)."}]'::jsonb,
    1,
    'published',
    'Hoàng Thị Mai',
    'hoangthimai@smartenglish.vn',
    NOW() - INTERVAL '20 days',
    NOW() - INTERVAL '5 days'
),
(
    'Passive Voice in Academic & IELTS Writing',
    'Passive Voice',
    'B2',
    'Ứng dụng câu bị động để tăng tính khách quan và trang trọng trong văn phong học thuật, quy trình sản xuất IELTS Task 1.',
    'S + be + V3/ed (+ by O)',
    '["Dùng khi người thực hiện hành động không quan trọng, không rõ hoặc muốn nhấn mạnh vào đối tượng chịu tác động.", "Cấu trúc bị động đặc biệt: It is reported/believed that... hoặc S + is said to + V."]'::jsonb,
    '[{"en": "The raw materials are transported to the manufacturing plant.", "vi": "Nguyên liệu thô được vận chuyển đến nhà máy sản xuất."}, {"en": "It is widely believed that education stimulates economic growth.", "vi": "Người ta tin rằng giáo dục thúc đẩy tăng trưởng kinh tế."}]'::jsonb,
    '[{"question": "Millions of smartphones ___ (produce) in Vietnam each year.", "options": ["produce", "are produced", "have produced", "are producing"], "correctIndex": 1, "answer": "are produced", "type": "fill-in", "explanation": "Chủ ngữ chịu tác động (hàng triệu smartphone được sản xuất)."}]'::jsonb,
    1,
    'published',
    'Vũ Đức Thắng',
    'vuducthang@smartenglish.vn',
    NOW() - INTERVAL '18 days',
    NOW() - INTERVAL '3 days'
),
(
    'Relative Clauses with Prepositions',
    'Relative Clauses',
    'B2',
    'Mệnh đề quan hệ đi kèm giới từ (whom, which) trong văn phong học thuật trang trọng.',
    'Preposition + whom (người) / which (vật)',
    '["Trong văn phong trang trọng, giới từ đứng trước đại từ quan hệ (in which, to whom, with which).", "Không dùng that hoặc who ngay sau giới từ."]'::jsonb,
    '[{"en": "The professor to whom I was speaking is a leading researcher in AI.", "vi": "Vị giáo sư mà tôi đang trò chuyện là nhà nghiên cứu hàng đầu về AI."}, {"en": "This is the conference at which the new curriculum was launched.", "vi": "Đây là hội nghị nơi chương trình giảng dạy mới được ra mắt."}]'::jsonb,
    '[{"question": "The company for ___ she works is expanding rapidly.", "options": ["that", "which", "whom", "where"], "correctIndex": 1, "answer": "which", "type": "multiple-choice", "explanation": "Sau giới từ for chỉ vật (the company) dùng which."}]'::jsonb,
    1,
    'published',
    'Nguyen Van A',
    'nguyenvana@smartenglish.vn',
    NOW() - INTERVAL '15 days',
    NOW() - INTERVAL '4 days'
),
(
    'Inversion with Negative Adverbials',
    'Advanced Inversion',
    'C1',
    'Đảo ngữ nâng cao với các trạng từ phủ định: Never, Rarely, Seldom, Hardly... when, No sooner... than.',
    'Negative Adverb + Auxiliary Verb + Subject + Main Verb',
    '["Khi trạng từ mang nghĩa phủ định hoặc bán phủ định đứng đầu câu, trợ động từ phải đứng trước chủ ngữ.", "Hardly / Scarcely + had + S + V3/ed + when + S + V2/ed.", "No sooner + had + S + V3/ed + than + S + V2/ed."]'::jsonb,
    '[{"en": "Seldom have I witnessed such dedication from our students.", "vi": "Hiếm khi tôi chứng kiến sự tận tụy như vậy từ học viên của chúng ta."}, {"en": "Hardly had the bell rung when the students ran out.", "vi": "Chuông vừa kịp reo thì học sinh đã ùa ra ngoài."}]'::jsonb,
    '[{"question": "Not only ___ (he / pass) the exam, but he also achieved the highest score.", "options": ["did he pass", "he passed", "has he passed", "does he pass"], "correctIndex": 0, "answer": "did he pass", "type": "fill-in", "explanation": "Đảo ngữ với Not only ở thì quá khứ đơn: Not only did he pass..."}]'::jsonb,
    1,
    'published',
    'Quản trị viên Hệ thống',
    'admin@smartenglish.com',
    NOW() - INTERVAL '12 days',
    NOW() - INTERVAL '2 days'
),
(
    'Mixed Conditionals (Type 2 + Type 3)',
    'Conditionals',
    'C1',
    'Câu điều kiện hỗn hợp kết hợp giả định quá khứ - kết quả hiện tại và giả định hiện tại - kết quả quá khứ.',
    'If + S + had + V3/ed, S + would + V (Hiện tại) | If + S + V2/ed, S + would have + V3/ed',
    '["Dùng khi thời điểm của mệnh đề If và mệnh đề chính không cùng một mốc thời gian.", "Thường có trạng từ thời gian đi kèm như now, today, yesterday."]'::jsonb,
    '[{"en": "If I had studied harder last year, I would be at university now.", "vi": "Nếu năm ngoái tôi chăm học hơn thì bây giờ tôi đã đang học đại học rồi."}]'::jsonb,
    '[{"question": "If she were more careful, she ___ (not / make) that mistake yesterday.", "options": ["would not make", "would not have made", "will not make", "had not made"], "correctIndex": 1, "answer": "would not have made", "type": "fill-in", "explanation": "Điều kiện bản chất ở hiện tại (were) nhưng kết quả trong quá khứ (yesterday)."}]'::jsonb,
    1,
    'draft',
    'Tran Thi B',
    'tranthib@smartenglish.vn',
    NOW() - INTERVAL '10 days',
    NOW() - INTERVAL '1 days'
),
(
    'Gerunds vs Infinitives with Meaning Change',
    'Gerunds & Infinitives',
    'B1',
    'Phân biệt các động từ đi với V-ing hoặc To-V làm thay đổi ý nghĩa (remember, forget, stop, regret, try).',
    'Verb + V-ing (Đã xảy ra trong quá khứ) vs Verb + to-V (Cần làm / Tương lai)',
    '["Stop to do: Dừng lại để làm gì | Stop doing: Dừng hẳn việc đang làm.", "Remember to do: Nhớ phải làm gì | Remember doing: Nhớ là đã làm gì trong quá khứ.", "Try to do: Cố gắng làm gì khó khăn | Try doing: Thử làm gì xem kết quả ra sao."]'::jsonb,
    '[{"en": "I stopped drinking coffee 2 months ago.", "vi": "Tôi đã dừng uống cà phê 2 tháng trước (bỏ hẳn)."}, {"en": "On the way home, I stopped to buy some bread.", "vi": "Trên đường về nhà, tôi dừng lại để mua bánh mì."}]'::jsonb,
    '[{"question": "Don''t forget ___ (lock) the front door before leaving.", "options": ["locking", "to lock", "lock", "locked"], "correctIndex": 1, "answer": "to lock", "type": "fill-in", "explanation": "Nhớ phải làm việc gì trong tương lai (forget to lock)."}]'::jsonb,
    1,
    'published',
    'Hoàng Thị Mai',
    'hoangthimai@smartenglish.vn',
    NOW() - INTERVAL '8 days',
    NOW() - INTERVAL '2 days'
),
(
    'Reported Speech & Time Expression Changes',
    'Reported Speech',
    'B1',
    'Quy tắc lùi thì, đổi đại từ và biến đổi trạng từ chỉ thời gian, nơi chốn trong câu tường thuật gián tiếp.',
    'S + said (that) / told + O (that) + Clause (Lùi 1 thì)',
    '["Now -> Then, Today -> That day, Tomorrow -> The next day / The following day.", "Yesterday -> The day before / The previous day, Here -> There, This -> That.", "Câu hỏi Yes/No dùng If / Whether. Câu hỏi Wh- giữ nguyên từ để hỏi."]'::jsonb,
    '[{"en": "\"I am working on a new lesson today,\" she said -> She said that she was working on a new lesson that day.", "vi": "\"Hôm nay tôi đang soạn bài mới,\" cô ấy nói -> Cô ấy nói rằng hôm đó cô ấy đang soạn bài mới."}]'::jsonb,
    '[{"question": "\"Where do you live?\" he asked me -> He asked me where I ___.", "options": ["lived", "live", "am living", "have lived"], "correctIndex": 0, "answer": "lived", "type": "fill-in", "explanation": "Lùi thì từ hiện tại đơn (do you live) về quá khứ đơn (lived)."}]'::jsonb,
    1,
    'published',
    'Vũ Đức Thắng',
    'vuducthang@smartenglish.vn',
    NOW() - INTERVAL '6 days',
    NOW() - INTERVAL '1 days'
),
(
    'Cleft Sentences for Focus & Emphasis',
    'Advanced Inversion',
    'C1',
    'Câu chẻ với \"It is/was... that\" và \"What... is/was\" nhằm nhấn mạnh chủ ngữ, tân ngữ hoặc trạng ngữ.',
    'It + is/was + Emphasized Element + that/who + Clause | What + Clause + is/was + Focus',
    '["Nhấn mạnh chủ ngữ: It was John who broke the vase.", "Nhấn mạnh trạng ngữ thời gian: It was only in 2020 that online learning became mainstream.", "Wh- cleft: What we really need is more practical speaking practice."]'::jsonb,
    '[{"en": "It was my English teacher who inspired me to study abroad.", "vi": "Chính là cô giáo dạy tiếng Anh đã truyền cảm hứng để tôi đi du học."}, {"en": "What surprises most learners is the variety of English accents.", "vi": "Điều làm hầu hết người học ngạc nhiên chính là sự đa dạng của các giọng tiếng Anh."}]'::jsonb,
    '[{"question": "It was yesterday ___ they finalized the new English curriculum.", "options": ["when", "that", "which", "where"], "correctIndex": 1, "answer": "that", "type": "multiple-choice", "explanation": "Cấu trúc câu chẻ chuẩn luôn dùng that để nối (It was yesterday that...)."}]'::jsonb,
    1,
    'published',
    'Quản trị viên Hệ thống',
    'admin@smartenglish.com',
    NOW() - INTERVAL '5 days',
    NOW() - INTERVAL '1 days'
),
(
    'Articles: A, An, The & Zero Article Rules',
    'Articles & Nouns',
    'A2',
    'Quy tắc dùng mạo từ xác định \"the\", mạo từ không xác định \"a/an\" và các trường hợp không dùng mạo từ.',
    'a/an + Singular Countable | the + Specific Noun | Ø + Plural/Uncountable in general',
    '["Dùng a/an khi nhắc tới một đối tượng lần đầu tiên hoặc mang tính chung chung.", "Dùng the khi đối tượng đã được nhắc tới trước đó hoặc là duy nhất (the sun, the world, the Internet).", "Không dùng mạo từ với: bữa ăn (breakfast, dinner), môn thể thao (football), tên quốc gia số ít (Vietnam, Japan)."]'::jsonb,
    '[{"en": "I bought a book yesterday. The book was written by an Oxford professor.", "vi": "Tôi đã mua một cuốn sách hôm qua. Cuốn sách đó được viết bởi một giáo sư Oxford."}]'::jsonb,
    '[{"question": "She plays ___ piano beautifully.", "options": ["a", "an", "the", "Ø"], "correctIndex": 2, "answer": "the", "type": "multiple-choice", "explanation": "Trước tên các loại nhạc cụ luôn dùng mạo từ the (the piano, the guitar)."}]'::jsonb,
    1,
    'published',
    'Nguyen Van A',
    'nguyenvana@smartenglish.vn',
    NOW() - INTERVAL '4 days',
    NOW() - INTERVAL '1 days'
),
(
    'Wish & If Only Structures for Present and Past',
    'Conditionals',
    'B2',
    'Diễn đạt ước muốn trái với thực tế ở hiện tại (Past Simple), quá khứ (Past Perfect) và tương lai (would/could).',
    'S + wish + S + V2/ed (Hiện tại) | S + wish + S + had + V3/ed (Quá khứ)',
    '["Ước cho hiện tại: Lùi về quá khứ đơn (to be dùng were).", "Ước cho quá khứ (tiếc nuối): Lùi về quá khứ hoàn thành (had + V3/ed).", "Ước cho tương lai / phàn nàn: wish + would / could + V."]'::jsonb,
    '[{"en": "I wish I had more free time to practice speaking English.", "vi": "Tôi ước gì mình có nhiều thời gian rảnh hơn để luyện nói tiếng Anh."}, {"en": "I wish I hadn''t missed yesterday''s live workshop.", "vi": "Tôi ước gì hôm qua mình đã không bỏ lỡ buổi workshop trực tuyến."}]'::jsonb,
    '[{"question": "I feel sick. I wish I ___ (not / eat) so much spicy food.", "options": ["did not eat", "had not eaten", "would not eat", "do not eat"], "correctIndex": 1, "answer": "had not eaten", "type": "fill-in", "explanation": "Ước cho một việc đã xảy ra trong quá khứ dẫn đến tiếc nuối hiện tại: had not eaten."}]'::jsonb,
    1,
    'draft',
    'Tran Thi B',
    'tranthib@smartenglish.vn',
    NOW() - INTERVAL '2 days',
    NOW() - INTERVAL '6 hours'
);
