-- =============================================================================
-- V17: Tạo bảng reading_passages và seed dữ liệu mẫu
-- Mục đích: Bảng chuyên biệt cho học liệu Đọc hiểu (Reading Comprehension)
-- =============================================================================

-- 1. Tạo bảng reading_passages
CREATE TABLE IF NOT EXISTS content.reading_passages (
    id            BIGSERIAL PRIMARY KEY,
    title_vi      VARCHAR(300) NOT NULL,
    title_en      VARCHAR(300) NOT NULL,
    topic         VARCHAR(100) NOT NULL DEFAULT 'General',
    cefr_level    VARCHAR(5)   NOT NULL DEFAULT 'B1',
    passage_text  TEXT         NOT NULL,
    description   TEXT,
    word_count    INTEGER      NOT NULL DEFAULT 0,
    estimated_min SMALLINT     NOT NULL DEFAULT 5,
    xp_reward     INTEGER      NOT NULL DEFAULT 30,
    key_vocabulary JSONB        DEFAULT '[]'::JSONB,
    questions     JSONB        DEFAULT '[]'::JSONB,
    question_count INTEGER     NOT NULL DEFAULT 0,
    status        VARCHAR(20)  NOT NULL DEFAULT 'published',
    created_by    BIGINT,
    author_name   VARCHAR(200),
    author_email  VARCHAR(200),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ,
    deleted_at    TIMESTAMPTZ
);

-- 2. Tạo indexes để tối ưu query
CREATE INDEX IF NOT EXISTS idx_reading_passages_cefr_level ON content.reading_passages(cefr_level);
CREATE INDEX IF NOT EXISTS idx_reading_passages_topic ON content.reading_passages(topic);
CREATE INDEX IF NOT EXISTS idx_reading_passages_status ON content.reading_passages(status);
CREATE INDEX IF NOT EXISTS idx_reading_passages_deleted_at ON content.reading_passages(deleted_at);
CREATE INDEX IF NOT EXISTS idx_reading_passages_created_at ON content.reading_passages(created_at DESC);

-- 3. Seed dữ liệu mẫu
INSERT INTO content.reading_passages
    (title_vi, title_en, topic, cefr_level, passage_text, description, word_count, estimated_min, xp_reward, key_vocabulary, questions, question_count, status, author_name, author_email)
VALUES
(
    'Trí Tuệ Nhân Tạo Đang Thay Đổi Cách Chúng Ta Học Ngoại Ngữ',
    'How Artificial Intelligence Is Changing the Way We Learn Foreign Languages',
    'Technology',
    'B2',
    'Artificial Intelligence (AI) is revolutionizing language learning in unprecedented ways. Unlike traditional methods that relied on memorization and repetition, modern AI-powered platforms can analyze a learner''s strengths and weaknesses in real time, adapting the curriculum to suit individual needs. Applications like Duolingo, Babbel, and Rosetta Stone now incorporate machine learning algorithms that track user progress and predict which areas require more attention.

One of the most significant breakthroughs has been in natural language processing (NLP). This technology enables computers to understand, interpret, and generate human language with remarkable accuracy. As a result, AI tutors can now hold conversations with language learners, providing instant feedback on pronunciation, grammar, and vocabulary usage. This conversational practice, once only possible with a human partner, is now available anytime and anywhere.

Furthermore, AI has made language learning more accessible to people with disabilities. Text-to-speech and speech-to-text technologies help those with visual or motor impairments engage with language content more effectively. The democratization of language education through AI means that high-quality instruction is no longer limited to those who can afford private tutors or language schools.

However, critics argue that AI lacks the cultural nuance and empathy that human teachers provide. Language is deeply intertwined with culture, and understanding idiomatic expressions, humor, and social context often requires human insight. While AI continues to advance, many educators believe that the most effective approach combines technology with traditional human instruction.',
    'Bài đọc về cách AI đang cách mạng hóa việc học ngoại ngữ, bao gồm NLP, học thích nghi và tính tiếp cận.',
    230,
    8,
    40,
    '[
        {"word": "revolutionize", "meaningVi": "cách mạng hóa", "ipaUs": "/ˌrevəˈluːʃənaɪz/", "example": "AI is revolutionizing education worldwide."},
        {"word": "unprecedented", "meaningVi": "chưa từng có tiền lệ", "ipaUs": "/ʌnˈpresɪdentɪd/", "example": "The changes happened at an unprecedented speed."},
        {"word": "curriculum", "meaningVi": "chương trình giảng dạy", "ipaUs": "/kəˈrɪkjələm/", "example": "The new curriculum focuses on critical thinking."},
        {"word": "algorithm", "meaningVi": "thuật toán", "ipaUs": "/ˈælɡərɪðəm/", "example": "Machine learning algorithms analyze large datasets."},
        {"word": "democratization", "meaningVi": "sự dân chủ hóa", "ipaUs": "/dɪˌmɒkrətɪˈzeɪʃən/", "example": "The democratization of education is a key goal."}
    ]'::JSONB,
    '[
        {"id": 1, "questionText": "According to the passage, what is a key advantage of AI-powered language learning platforms?", "options": ["A. They are completely free of charge", "B. They can adapt the curriculum to individual learner needs", "C. They replace all human teachers", "D. They only work for advanced learners"], "correctAnswer": "B", "explanationVi": "Đoạn văn đầu nêu rõ: AI phân tích điểm mạnh/yếu của người học và điều chỉnh chương trình học theo từng cá nhân."},
        {"id": 2, "questionText": "What does NLP stand for according to the passage?", "options": ["A. New Learning Platform", "B. Natural Language Processing", "C. Neural Learning Program", "D. Network Language Protocol"], "correctAnswer": "B", "explanationVi": "Đoạn 2 đề cập rõ: NLP = Natural Language Processing (Xử lý ngôn ngữ tự nhiên)."},
        {"id": 3, "questionText": "How has AI benefited people with disabilities according to the passage?", "options": ["A. By providing free language courses", "B. By offering text-to-speech and speech-to-text technologies", "C. By creating special schools for disabled learners", "D. By reducing the cost of private tutoring"], "correctAnswer": "B", "explanationVi": "Đoạn 3 đề cập công nghệ text-to-speech và speech-to-text giúp người có khuyết tật học ngôn ngữ hiệu quả hơn."},
        {"id": 4, "questionText": "What concern do critics raise about AI language learning?", "options": ["A. AI is too expensive for average learners", "B. AI makes language learning too easy", "C. AI lacks cultural nuance and empathy", "D. AI cannot process spoken language"], "correctAnswer": "C", "explanationVi": "Đoạn cuối nêu quan điểm phản bác: AI thiếu sắc thái văn hóa và sự đồng cảm mà giáo viên con người có."}
    ]'::JSONB,
    4,
    'published',
    'Ban Biên Tập SmartEnglish',
    'system@smartenglish.vn'
),
(
    'Biến Đổi Khí Hậu: Thách Thức Lớn Nhất Của Thế Kỷ 21',
    'Climate Change: The Greatest Challenge of the 21st Century',
    'Environment',
    'B1',
    'Climate change refers to long-term shifts in global temperatures and weather patterns. While some of these changes are natural, scientific evidence overwhelmingly shows that human activities have been the main driver of climate change since the mid-20th century.

The primary cause is the burning of fossil fuels — coal, oil, and natural gas — which releases greenhouse gases, particularly carbon dioxide and methane, into the atmosphere. These gases trap heat from the sun, causing the planet to warm. This phenomenon is known as the greenhouse effect.

The consequences of climate change are already visible worldwide. Rising sea levels threaten coastal cities. Extreme weather events, such as hurricanes, floods, and droughts, have become more frequent and severe. Many plant and animal species face extinction as their habitats change too rapidly for them to adapt.

International cooperation is essential to address this crisis. The Paris Agreement, signed by nearly 200 countries in 2015, aims to limit global warming to well below 2 degrees Celsius above pre-industrial levels. However, experts warn that current commitments are insufficient. Individuals can also make a difference by reducing energy consumption, choosing sustainable products, and supporting renewable energy initiatives.',
    'Bài đọc về biến đổi khí hậu, nguyên nhân, hậu quả và các giải pháp quốc tế.',
    190,
    6,
    30,
    '[
        {"word": "fossil fuels", "meaningVi": "nhiên liệu hóa thạch", "ipaUs": "/ˈfɒsl fjuːəlz/", "example": "We need to reduce our dependence on fossil fuels."},
        {"word": "greenhouse effect", "meaningVi": "hiệu ứng nhà kính", "ipaUs": "/ˈɡriːnhaʊs ɪˈfekt/", "example": "The greenhouse effect causes global temperatures to rise."},
        {"word": "phenomenon", "meaningVi": "hiện tượng", "ipaUs": "/fɪˈnɒmɪnən/", "example": "Climate change is a complex global phenomenon."},
        {"word": "extinction", "meaningVi": "tuyệt chủng", "ipaUs": "/ɪkˈstɪŋkʃən/", "example": "Many species are facing extinction due to habitat loss."},
        {"word": "renewable", "meaningVi": "có thể tái tạo", "ipaUs": "/rɪˈnjuːəbl/", "example": "Solar and wind energy are renewable sources."}
    ]'::JSONB,
    '[
        {"id": 1, "questionText": "What is identified as the primary cause of modern climate change?", "options": ["A. Natural geological processes", "B. Burning of fossil fuels", "C. Volcanic eruptions", "D. Solar flares"], "correctAnswer": "B", "explanationVi": "Đoạn 2 nêu rõ: đốt nhiên liệu hóa thạch là nguyên nhân chính gây ra biến đổi khí hậu."},
        {"id": 2, "questionText": "What goal did the Paris Agreement set for global warming?", "options": ["A. Keep warming below 1 degree Celsius", "B. Eliminate all greenhouse gases by 2030", "C. Limit warming to well below 2 degrees Celsius", "D. Reduce fossil fuel use by 50%"], "correctAnswer": "C", "explanationVi": "Đoạn cuối đề cập mục tiêu của Thỏa thuận Paris: hạn chế mức tăng nhiệt độ toàn cầu ở mức dưới 2°C."},
        {"id": 3, "questionText": "What is the greenhouse effect?", "options": ["A. A method of growing plants indoors", "B. A phenomenon where greenhouse gases trap heat from the sun", "C. A type of severe weather event", "D. An international climate agreement"], "correctAnswer": "B", "explanationVi": "Đoạn 2 giải thích: khí nhà kính giữ nhiệt từ mặt trời, làm trái đất nóng lên – đó là hiệu ứng nhà kính."}
    ]'::JSONB,
    3,
    'published',
    'Ban Biên Tập SmartEnglish',
    'system@smartenglish.vn'
),
(
    'Sức Mạnh Của Thói Quen: Khoa Học Đằng Sau Hành Vi Hàng Ngày',
    'The Power of Habits: The Science Behind Our Daily Behaviors',
    'Science',
    'B2',
    'Every day, millions of decisions are made without conscious thought. Habits — automatic behaviors triggered by specific cues — govern much of our daily lives. Understanding how habits form and how they can be changed has become a major focus of neuroscience and psychology research.

Neuroscientists have discovered that habits are stored in a part of the brain called the basal ganglia. When we repeat a behavior consistently in response to a particular cue, neural pathways strengthen, making the behavior increasingly automatic. This process, called chunking, allows the brain to conserve energy for more complex tasks.

According to researcher Charles Duhigg, author of "The Power of Habit," every habit follows a three-step loop: a cue (trigger), a routine (the behavior itself), and a reward (the benefit that reinforces the habit). Understanding this loop is key to changing unwanted habits or building new ones.

To change a habit, experts recommend keeping the cue and reward the same while replacing the routine. For example, if stress triggers the habit of eating junk food (the reward being pleasure), one might substitute exercise or meditation as the new routine. This approach respects the brain''s natural wiring while redirecting behavior toward healthier choices.',
    'Bài đọc về khoa học của thói quen, cơ chế não bộ và cách thay đổi thói quen hiệu quả.',
    210,
    7,
    35,
    '[
        {"word": "basal ganglia", "meaningVi": "hạch nền (não)", "ipaUs": "/ˈbeɪzəl ˈɡæŋɡliə/", "example": "The basal ganglia plays a crucial role in habit formation."},
        {"word": "neural pathways", "meaningVi": "đường dẫn thần kinh", "ipaUs": "/ˈnjʊərəl ˈpɑːθweɪz/", "example": "Repetition strengthens neural pathways in the brain."},
        {"word": "chunking", "meaningVi": "gom nhóm (hành vi tự động)", "ipaUs": "/ˈtʃʌŋkɪŋ/", "example": "Chunking helps the brain automate routine tasks."},
        {"word": "reinforce", "meaningVi": "củng cố, gia cố", "ipaUs": "/ˌriːɪnˈfɔːrs/", "example": "Rewards reinforce positive behaviors."},
        {"word": "substitute", "meaningVi": "thay thế", "ipaUs": "/ˈsʌbstɪtjuːt/", "example": "You can substitute exercise for unhealthy snacking."}
    ]'::JSONB,
    '[
        {"id": 1, "questionText": "Where in the brain are habits stored?", "options": ["A. The cerebral cortex", "B. The hippocampus", "C. The basal ganglia", "D. The prefrontal lobe"], "correctAnswer": "C", "explanationVi": "Đoạn 2 nêu rõ: thói quen được lưu trữ trong hạch nền (basal ganglia) của não bộ."},
        {"id": 2, "questionText": "What are the three steps of the habit loop according to Charles Duhigg?", "options": ["A. Plan, act, review", "B. Cue, routine, reward", "C. Trigger, response, consequence", "D. Stimulus, behavior, outcome"], "correctAnswer": "B", "explanationVi": "Đoạn 3 mô tả vòng lặp thói quen 3 bước của Duhigg: cue (gợi ý) → routine (hành vi) → reward (phần thưởng)."},
        {"id": 3, "questionText": "What does the author suggest to change an unwanted habit?", "options": ["A. Eliminate both the cue and the reward completely", "B. Ignore the habit until it disappears", "C. Keep the cue and reward, but change the routine", "D. Replace the reward with a punishment"], "correctAnswer": "C", "explanationVi": "Đoạn cuối khuyến nghị: giữ nguyên cue và reward, chỉ thay thế routine (hành vi giữa chúng)."},
        {"id": 4, "questionText": "Why does the brain form habits according to the passage?", "options": ["A. To make us feel more creative", "B. To conserve energy for complex tasks", "C. To improve our memory", "D. To strengthen our willpower"], "correctAnswer": "B", "explanationVi": "Đoạn 2 giải thích: não tự động hóa hành vi (chunking) để tiết kiệm năng lượng cho những nhiệm vụ phức tạp hơn."}
    ]'::JSONB,
    4,
    'published',
    'Ban Biên Tập SmartEnglish',
    'system@smartenglish.vn'
),
(
    'Kinh Tế Xanh: Con Đường Tới Tương Lai Bền Vững',
    'The Green Economy: A Path Towards a Sustainable Future',
    'Business',
    'C1',
    'The transition to a green economy represents one of the most significant economic transformations of our time. A green economy is broadly defined as one that results in improved human well-being and social equity, while significantly reducing environmental risks and ecological scarcities. In essence, it is an economy that is low-carbon, resource-efficient, and socially inclusive.

Traditional economic models have long been criticized for externalizing environmental costs — treating clean air, water, and biodiversity as free resources to be exploited without consequence. The green economy paradigm challenges this assumption by internalizing environmental costs into market prices, thereby incentivizing businesses and consumers to make more sustainable choices.

Green finance has emerged as a critical tool in this transition. Green bonds, sustainability-linked loans, and ESG (Environmental, Social, and Governance) investing have grown dramatically over the past decade, with global green bond issuance surpassing $500 billion annually. These financial instruments direct capital toward projects that deliver environmental benefits while generating financial returns.

Critics of the green economy concept argue that market-based solutions alone are insufficient to address the scale of the environmental crisis. They contend that structural changes in production and consumption patterns, supported by robust regulatory frameworks, are necessary complements to market incentives. The debate highlights the complexity of transitioning to an economy that simultaneously serves ecological and human development goals.',
    'Bài đọc nâng cao về kinh tế xanh, tài chính xanh và những tranh luận xung quanh việc chuyển đổi sang mô hình kinh tế bền vững.',
    255,
    9,
    50,
    '[
        {"word": "externalize", "meaningVi": "ngoại hóa (chi phí)", "ipaUs": "/ɪkˈstɜːnəlaɪz/", "example": "Companies that externalize costs harm the environment."},
        {"word": "paradigm", "meaningVi": "mô hình, hệ hình", "ipaUs": "/ˈpærədaɪm/", "example": "A new economic paradigm is needed for sustainability."},
        {"word": "internalize", "meaningVi": "nội hóa", "ipaUs": "/ɪnˈtɜːnəlaɪz/", "example": "Carbon taxes help internalize environmental costs."},
        {"word": "ESG", "meaningVi": "Môi trường, Xã hội và Quản trị", "ipaUs": "/iː es dʒiː/", "example": "ESG criteria are increasingly used in investment decisions."},
        {"word": "issuance", "meaningVi": "sự phát hành", "ipaUs": "/ˈɪʃuːəns/", "example": "Green bond issuance has grown significantly in recent years."}
    ]'::JSONB,
    '[
        {"id": 1, "questionText": "How does the passage define a green economy?", "options": ["A. An economy based entirely on solar energy", "B. An economy that is low-carbon, resource-efficient, and socially inclusive", "C. An economy with zero industrial production", "D. An economy focused only on agricultural sectors"], "correctAnswer": "B", "explanationVi": "Đoạn 1 định nghĩa: kinh tế xanh là nền kinh tế ít carbon, sử dụng tài nguyên hiệu quả và hòa nhập xã hội."},
        {"id": 2, "questionText": "What does \"internalizing environmental costs\" mean in the context of the passage?", "options": ["A. Building factories inside natural reserves", "B. Including environmental costs in market prices", "C. Relocating industries to developing countries", "D. Eliminating all forms of environmental regulation"], "correctAnswer": "B", "explanationVi": "Đoạn 2 giải thích: nội hóa chi phí môi trường nghĩa là đưa những chi phí này vào giá thị trường."},
        {"id": 3, "questionText": "According to the passage, how much did global green bond issuance surpass annually?", "options": ["A. $5 billion", "B. $50 billion", "C. $500 billion", "D. $5 trillion"], "correctAnswer": "C", "explanationVi": "Đoạn 3 nêu số liệu: phát hành trái phiếu xanh toàn cầu vượt 500 tỷ USD hàng năm."},
        {"id": 4, "questionText": "What do critics of the green economy concept argue?", "options": ["A. Green bonds are too risky for investors", "B. Market-based solutions alone are insufficient", "C. ESG investing harms economic growth", "D. The green economy benefits only wealthy nations"], "correctAnswer": "B", "explanationVi": "Đoạn 4 trình bày quan điểm phản bác: giải pháp thị trường thuần túy không đủ để giải quyết khủng hoảng môi trường."}
    ]'::JSONB,
    4,
    'published',
    'Ban Biên Tập SmartEnglish',
    'system@smartenglish.vn'
),
(
    'Phong Trào Slow Food: Phản Ứng Với Văn Hóa Ăn Nhanh',
    'The Slow Food Movement: A Response to Fast Food Culture',
    'Culture',
    'A2',
    'In 1989, an Italian food activist named Carlo Petrini started the Slow Food movement. He created it as a response to the opening of a McDonald''s restaurant near the Spanish Steps in Rome. Petrini believed that fast food was destroying traditional food cultures and local farming.

The Slow Food movement has three main goals. First, it wants food to be good — meaning it should taste good and be healthy. Second, it wants food to be clean — meaning it should be produced without harming the environment. Third, it wants food to be fair — meaning farmers and food workers should receive fair wages for their work.

Today, Slow Food is a global organization with more than 100,000 members in 160 countries. It supports small, local farmers and traditional food producers. It also educates people about where their food comes from and how it is made.

The movement organizes events like "Taste of the World" festivals, where people can discover traditional foods from different cultures. It also maintains a list called the "Ark of Taste," which documents endangered traditional foods and drinks from around the world — products that risk disappearing forever if people do not support them.',
    'Bài đọc về phong trào Slow Food, mục tiêu và hoạt động toàn cầu của tổ chức này.',
    165,
    5,
    25,
    '[
        {"word": "activist", "meaningVi": "nhà hoạt động", "ipaUs": "/ˈæktɪvɪst/", "example": "She is an environmental activist who fights for clean air."},
        {"word": "traditional", "meaningVi": "truyền thống", "ipaUs": "/trəˈdɪʃənl/", "example": "They still follow traditional cooking methods."},
        {"word": "produce", "meaningVi": "sản xuất; nông sản", "ipaUs": "/prəˈdjuːs/", "example": "Local farmers produce fresh vegetables every week."},
        {"word": "endangered", "meaningVi": "đang có nguy cơ tuyệt chủng/biến mất", "ipaUs": "/ɪnˈdeɪndʒərd/", "example": "Many traditional recipes are now endangered."},
        {"word": "document", "meaningVi": "ghi chép, tư liệu hóa", "ipaUs": "/ˈdɒkjument/", "example": "Scientists document changes in the ecosystem."}
    ]'::JSONB,
    '[
        {"id": 1, "questionText": "Why did Carlo Petrini start the Slow Food movement?", "options": ["A. To open more Italian restaurants worldwide", "B. To protest the opening of a fast food restaurant near a famous site in Rome", "C. To help McDonald''s improve its food quality", "D. To promote Italian cuisine in other countries"], "correctAnswer": "B", "explanationVi": "Đoạn 1 giải thích: Petrini khởi động phong trào Slow Food để phản đối việc mở nhà hàng McDonald''s gần Bậc thang Tây Ban Nha ở Rome."},
        {"id": 2, "questionText": "What does the \"Ark of Taste\" document?", "options": ["A. The history of the Slow Food movement", "B. Lists of the world''s best restaurants", "C. Endangered traditional foods and drinks", "D. Recipes from famous Italian chefs"], "correctAnswer": "C", "explanationVi": "Đoạn cuối giải thích: Ark of Taste (Hòm tàu Vị giác) ghi lại những thực phẩm và đồ uống truyền thống đang có nguy cơ biến mất."},
        {"id": 3, "questionText": "How many members does the Slow Food movement have today?", "options": ["A. More than 10,000", "B. More than 100,000", "C. More than 1 million", "D. About 50,000"], "correctAnswer": "B", "explanationVi": "Đoạn 3 nêu: tổ chức có hơn 100.000 thành viên tại 160 quốc gia."}
    ]'::JSONB,
    3,
    'published',
    'Ban Biên Tập SmartEnglish',
    'system@smartenglish.vn'
);
