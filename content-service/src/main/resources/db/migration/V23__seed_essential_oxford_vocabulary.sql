-- =====================================================================
-- V23: SEED ESSENTIAL FOUNDATIONAL VOCABULARY (PHUONG AN 2)
-- Bo sung kho tu vung can ban chuan Oxford & CEFR (A1-C1) cho toan bo chu de
-- =====================================================================

-- Chu de 1: travel
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'destination', '/ˌdes.təˈneɪ.ʃən/', '/ˌdes.təˈneɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=destination&type=2', 'NOUN', 'B1', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('destination'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Điểm đến, đích đến', 'The place to which someone or something is going or being sent.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('destination')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Paris is one of the most popular tourist destinations in the world.', 'Paris là một trong những điểm đến du lịch phổ biến nhất thế giới.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('destination')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'departure', '/dɪˈpɑːr.tʃɚ/', '/dɪˈpɑːr.tʃɚ/', 'https://dict.youdao.com/dictvoice?audio=departure&type=2', 'NOUN', 'B1', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('departure'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự khởi hành, sự xuất phát', 'The action of leaving, especially to start a journey.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('departure')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Please check the departure board for flight gate information.', 'Vui lòng kiểm tra bảng giờ khởi hành để biết thông tin cổng lên máy bay.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('departure')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'boarding', '/ˈbɔːr.dɪŋ/', '/ˈbɔːr.dɪŋ/', 'https://dict.youdao.com/dictvoice?audio=boarding&type=2', 'NOUN', 'A2', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('boarding'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Việc lên máy bay / tàu xe', 'The action of getting on or into a ship, aircraft, or other vehicle.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('boarding')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Boarding will begin approximately thirty minutes before flight time.', 'Việc lên máy bay sẽ bắt đầu khoảng ba mươi phút trước giờ bay.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('boarding')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'luggage', '/ˈlʌɡ.ɪdʒ/', '/ˈlʌɡ.ɪdʒ/', 'https://dict.youdao.com/dictvoice?audio=luggage&type=2', 'NOUN', 'A2', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('luggage'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hành lý mang theo', 'Suitcases or other bags in which to pack personal belongings for traveling.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('luggage')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'You are allowed to bring one piece of carry-on luggage on the plane.', 'Bạn được phép mang theo một kiện hành lý xách tay lên máy bay.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('luggage')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'passport', '/ˈpæs.pɔːrt/', '/ˈpæs.pɔːrt/', 'https://dict.youdao.com/dictvoice?audio=passport&type=2', 'NOUN', 'A1', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('passport'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hộ chiếu xuất nhập cảnh', 'An official document issued by a government certifying identity and citizenship.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('passport')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Make sure your passport is valid for at least six months before departure.', 'Hãy chắc chắn rằng hộ chiếu của bạn còn hạn ít nhất sáu tháng trước ngày khởi hành.', 'medium', 'A1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('passport')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'souvenir', '/ˌsuː.vəˈnɪr/', '/ˌsuː.vəˈnɪr/', 'https://dict.youdao.com/dictvoice?audio=souvenir&type=2', 'NOUN', 'A2', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('souvenir'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Quà lưu niệm, vật kỷ niệm', 'A thing that is kept as a reminder of a person, place, or event.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('souvenir')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'I bought a handcrafted souvenir to remember my trip to Hue.', 'Tôi đã mua một món quà lưu niệm thủ công để nhớ về chuyến đi Huế.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('souvenir')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'excursion', '/ɪkˈskɝː.ʒən/', '/ɪkˈskɝː.ʒən/', 'https://dict.youdao.com/dictvoice?audio=excursion&type=2', 'NOUN', 'B1', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('excursion'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Chuyến tham quan dã ngoại ngắn', 'A short journey or trip, especially one taken for pleasure.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('excursion')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'We went on a guided excursion to the ancient limestone caves.', 'Chúng tôi đã tham gia một chuyến tham quan có hướng dẫn viên đến các hang động đá vôi cổ xưa.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('excursion')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'passenger', '/ˈpæs.ən.dʒɚ/', '/ˈpæs.ən.dʒɚ/', 'https://dict.youdao.com/dictvoice?audio=passenger&type=2', 'NOUN', 'A2', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('passenger'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hành khách đi tàu xe/máy bay', 'A traveler on a public or private conveyance other than the driver.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('passenger')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'All passengers must fasten their seatbelts during take-off.', 'Tất cả hành khách phải thắt dây an toàn khi máy bay cất cánh.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('passenger')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'sightseeing', '/ˈsaɪtˌsiː.ɪŋ/', '/ˈsaɪtˌsiː.ɪŋ/', 'https://dict.youdao.com/dictvoice?audio=sightseeing&type=2', 'NOUN', 'A2', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('sightseeing'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hoạt động ngắm cảnh, tham quan', 'The activity of visiting places of interest in a particular location.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('sightseeing')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'We spent the entire afternoon sightseeing around the old town.', 'Chúng tôi dành cả buổi chiều để ngắm cảnh quanh khu phố cổ.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('sightseeing')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'terminal', '/ˈtɝː.mə.nəl/', '/ˈtɝː.mə.nəl/', 'https://dict.youdao.com/dictvoice?audio=terminal&type=2', 'NOUN', 'B1', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('terminal'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Nhà ga sân bay hoặc bến bãi', 'A building where passengers embark and disembark from aircraft or trains.', 1, 'NOUN', 'travel'
FROM content.words w WHERE LOWER(w.word) = LOWER('terminal')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'International flights depart from Terminal 2 of the airport.', 'Các chuyến bay quốc tế khởi hành từ Nhà ga số 2 của sân bay.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('terminal')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 2: technology
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'software', '/ˈsɑːft.wer/', '/ˈsɑːft.wer/', 'https://dict.youdao.com/dictvoice?audio=software&type=2', 'NOUN', 'A2', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('software'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phần mềm máy tính', 'The programs and other operating information used by a computer.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('software')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Our team is developing new educational software for language learners.', 'Đội ngũ của chúng tôi đang phát triển phần mềm giáo dục mới cho người học ngoại ngữ.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('software')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'database', '/ˈdeɪ.t̬ə.beɪs/', '/ˈdeɪ.t̬ə.beɪs/', 'https://dict.youdao.com/dictvoice?audio=database&type=2', 'NOUN', 'B1', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('database'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Cơ sở dữ liệu', 'A structured set of data held in a computer, especially one accessible in various ways.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('database')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The student records are stored securely in a cloud database.', 'Hồ sơ học viên được lưu trữ an toàn trong một cơ sở dữ liệu đám mây.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('database')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'interface', '/ˈɪn.t̬ɚ.feɪs/', '/ˈɪn.t̬ɚ.feɪs/', 'https://dict.youdao.com/dictvoice?audio=interface&type=2', 'NOUN', 'B1', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('interface'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Giao diện người dùng', 'A point where two systems, subjects, or organizations meet and interact.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('interface')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The mobile application has an intuitive, user-friendly interface.', 'Ứng dụng di động có giao diện trực quan và thân thiện với người dùng.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('interface')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'cybersecurity', '/ˌsaɪ.bɚ.səˈkjʊr.ə.t̬i/', '/ˌsaɪ.bɚ.səˈkjʊr.ə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=cybersecurity&type=2', 'NOUN', 'B2', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('cybersecurity'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'An ninh mạng, bảo mật thông tin', 'The state of being protected against the criminal or unauthorized use of electronic data.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('cybersecurity')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Financial institutions invest heavily in cybersecurity to protect customer data.', 'Các tổ chức tài chính đầu tư mạnh vào an ninh mạng để bảo vệ dữ liệu khách hàng.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('cybersecurity')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'automation', '/ˌɑː.t̬əˈmeɪ.ʃən/', '/ˌɑː.t̬əˈmeɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=automation&type=2', 'NOUN', 'B2', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('automation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Tự động hóa', 'The use of largely automatic equipment in a system of manufacturing or other production.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('automation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Automation helps reduce manual errors and speeds up operational efficiency.', 'Tự động hóa giúp giảm sai sót thủ công và đẩy nhanh hiệu quả vận hành.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('automation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'broadband', '/ˈbrɑːd.bænd/', '/ˈbrɑːd.bænd/', 'https://dict.youdao.com/dictvoice?audio=broadband&type=2', 'NOUN', 'B1', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('broadband'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Mạng băng thông rộng, Internet tốc độ cao', 'A high-capacity transmission technique using a wide range of frequencies.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('broadband')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'High-speed broadband access is essential for modern remote learning.', 'Truy cập mạng băng thông rộng tốc độ cao là thiết yếu cho việc học từ xa hiện đại.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('broadband')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'application', '/ˌæp.ləˈkeɪ.ʃən/', '/ˌæp.ləˈkeɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=application&type=2', 'NOUN', 'A2', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('application'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Ứng dụng phần mềm', 'A computer program designed to perform a specific function for the user.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('application')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'This mobile application helps you practice English pronunciation daily.', 'Ứng dụng di động này giúp bạn luyện phát âm tiếng Anh mỗi ngày.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('application')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'hardware', '/ˈhɑːrd.wer/', '/ˈhɑːrd.wer/', 'https://dict.youdao.com/dictvoice?audio=hardware&type=2', 'NOUN', 'A2', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('hardware'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phần cứng thiết bị máy tính', 'The machines, wiring, and other physical components of a computer or other electronic system.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('hardware')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Upgrading the hardware significantly improved the processing speed.', 'Việc nâng cấp phần cứng đã cải thiện đáng kể tốc độ xử lý.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('hardware')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'device', '/dɪˈvaɪs/', '/dɪˈvaɪs/', 'https://dict.youdao.com/dictvoice?audio=device&type=2', 'NOUN', 'A2', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('device'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Thiết bị điện tử', 'A thing made or adapted for a particular purpose, especially a piece of mechanical equipment.', 1, 'NOUN', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('device')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'You can synchronize your learning progress across multiple smart devices.', 'Bạn có thể đồng bộ hóa tiến độ học tập trên nhiều thiết bị thông minh.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('device')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'digital', '/ˈdɪdʒ.ə.t̬əl/', '/ˈdɪdʒ.ə.t̬əl/', 'https://dict.youdao.com/dictvoice?audio=digital&type=2', 'ADJECTIVE', 'A2', 2, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('digital'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Kỹ thuật số, thuộc về công nghệ số', 'Expressed in numerical digits, especially for computer use.', 1, 'ADJECTIVE', 'technology'
FROM content.words w WHERE LOWER(w.word) = LOWER('digital')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Digital transformation provides students with flexible online learning resources.', 'Chuyển đổi số cung cấp cho học viên nguồn học liệu trực tuyến linh hoạt.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('digital')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 3: business
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'investment', '/ɪnˈvest.mənt/', '/ɪnˈvest.mənt/', 'https://dict.youdao.com/dictvoice?audio=investment&type=2', 'NOUN', 'B1', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('investment'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Khoản đầu tư, sự đầu tư', 'The action or process of investing money for profit or material result.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('investment')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Education is the most rewarding long-term investment in your future.', 'Giáo dục là khoản đầu tư dài hạn xứng đáng nhất cho tương lai của bạn.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('investment')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'revenue', '/ˈrev.ə.nuː/', '/ˈrev.ə.nuː/', 'https://dict.youdao.com/dictvoice?audio=revenue&type=2', 'NOUN', 'B2', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('revenue'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Doanh thu, tổng thu nhập', 'Income, especially when of a company or organization and of a substantial nature.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('revenue')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The startup reported a steady increase in quarterly revenue.', 'Công ty khởi nghiệp báo cáo doanh thu hàng quý tăng trưởng ổn định.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('revenue')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'budget', '/ˈbʌdʒ.ɪt/', '/ˈbʌdʒ.ɪt/', 'https://dict.youdao.com/dictvoice?audio=budget&type=2', 'NOUN', 'B1', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('budget'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Ngân sách chi tiêu', 'An estimate of income and expenditure for a set period of time.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('budget')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'We need to plan our marketing budget carefully for the new fiscal year.', 'Chúng ta cần lập kế hoạch ngân sách tiếp thị cẩn thận cho năm tài chính mới.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('budget')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'transaction', '/trænˈzæk.ʃən/', '/trænˈzæk.ʃən/', 'https://dict.youdao.com/dictvoice?audio=transaction&type=2', 'NOUN', 'B1', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('transaction'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Giao dịch chuyển tiền/thương mại', 'An instance of buying or selling something; a business deal.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('transaction')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The payment transaction was completed securely via VietQR bank transfer.', 'Giao dịch thanh toán đã được hoàn tất an toàn qua chuyển khoản ngân hàng VietQR.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('transaction')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'entrepreneur', '/ˌɑːn.trə.prəˈnɝː/', '/ˌɑːn.trə.prəˈnɝː/', 'https://dict.youdao.com/dictvoice?audio=entrepreneur&type=2', 'NOUN', 'B2', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('entrepreneur'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Doanh nhân khởi nghiệp', 'A person who organizes and operates a business, taking on greater than normal financial risks.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('entrepreneur')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The young entrepreneur founded a successful online learning platform.', 'Doanh nhân trẻ đã sáng lập một nền tảng học trực tuyến thành công.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('entrepreneur')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'strategy', '/ˈstræt̬.ə.dʒi/', '/ˈstræt̬.ə.dʒi/', 'https://dict.youdao.com/dictvoice?audio=strategy&type=2', 'NOUN', 'B1', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('strategy'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Chiến lược, kế hoạch hành động', 'A plan of action or policy designed to achieve a major or overall aim.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('strategy')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'A clear learning strategy will help you achieve IELTS 7.0 much faster.', 'Một chiến lược học tập rõ ràng sẽ giúp bạn đạt IELTS 7.0 nhanh hơn nhiều.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('strategy')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'partnership', '/ˈpɑːrt.nɚ.ʃɪp/', '/ˈpɑːrt.nɚ.ʃɪp/', 'https://dict.youdao.com/dictvoice?audio=partnership&type=2', 'NOUN', 'B2', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('partnership'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Mối quan hệ đối tác, hợp tác', 'An association of two or more people as partners.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('partnership')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The university established a close partnership with international academies.', 'Trường đại học đã thiết lập mối quan hệ đối tác chặt chẽ với các học viện quốc tế.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('partnership')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'contract', '/ˈkɑːn.trækt/', '/ˈkɑːn.trækt/', 'https://dict.youdao.com/dictvoice?audio=contract&type=2', 'NOUN', 'B1', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('contract'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hợp đồng thỏa thuận', 'A written or spoken agreement, especially one concerning employment, sales, or tenancy.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('contract')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Please review all terms carefully before signing the official contract.', 'Vui lòng xem lại tất cả các điều khoản cẩn thận trước khi ký hợp đồng chính thức.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('contract')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'profit', '/ˈprɑː.fɪt/', '/ˈprɑː.fɪt/', 'https://dict.youdao.com/dictvoice?audio=profit&type=2', 'NOUN', 'B1', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('profit'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lợi nhuận tài chính', 'A financial gain, especially the difference between the amount earned and the amount spent.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('profit')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The company reinvested its net profit into research and technology innovation.', 'Công ty đã tái đầu tư lợi nhuận ròng vào nghiên cứu và đổi mới công nghệ.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('profit')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'negotiation', '/nəˌɡoʊ.ʃiˈeɪ.ʃən/', '/nəˌɡoʊ.ʃiˈeɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=negotiation&type=2', 'NOUN', 'B2', 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('negotiation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Cuộc đàm phán, thương lượng', 'Discussion aimed at reaching an agreement.', 1, 'NOUN', 'business'
FROM content.words w WHERE LOWER(w.word) = LOWER('negotiation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'After intensive negotiation, both sides agreed on mutual terms.', 'Sau cuộc đàm phán căng thẳng, cả hai bên đã thống nhất các điều khoản chung.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('negotiation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 4: health
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'symptom', '/ˈsɪmp.təm/', '/ˈsɪmp.təm/', 'https://dict.youdao.com/dictvoice?audio=symptom&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('symptom'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Triệu chứng bệnh', 'A physical or mental feature which is regarded as indicating a condition of disease.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('symptom')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Fever and fatigue are common symptoms of seasonal viral infections.', 'Sốt và mệt mỏi là những triệu chứng phổ biến của bệnh nhiễm virus theo mùa.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('symptom')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'prescription', '/prɪˈskrɪp.ʃən/', '/prɪˈskrɪp.ʃən/', 'https://dict.youdao.com/dictvoice?audio=prescription&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('prescription'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Đơn thuốc của bác sĩ', 'An instruction written by a medical practitioner that authorizes a patient to receive medicine.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('prescription')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'You can pick up your antibiotic prescription at the local pharmacy.', 'Bạn có thể lấy thuốc kháng sinh theo đơn tại hiệu thuốc địa phương.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('prescription')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'diagnosis', '/ˌdaɪ.əɡˈnoʊ.sɪs/', '/ˌdaɪ.əɡˈnoʊ.sɪs/', 'https://dict.youdao.com/dictvoice?audio=diagnosis&type=2', 'NOUN', 'B2', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('diagnosis'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự chẩn đoán bệnh', 'The identification of the nature of an illness or other problem by examination of symptoms.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('diagnosis')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Early diagnosis allows doctors to provide the most effective treatment plan.', 'Chẩn đoán sớm cho phép các bác sĩ đưa ra phác đồ điều trị hiệu quả nhất.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('diagnosis')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'treatment', '/ˈtriːt.mənt/', '/ˈtriːt.mənt/', 'https://dict.youdao.com/dictvoice?audio=treatment&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('treatment'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phương pháp điều trị, chữa trị', 'Medical care given to a patient for an illness or injury.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('treatment')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Regular physical therapy is an effective treatment for chronic back pain.', 'Vật lý trị liệu thường xuyên là một phương pháp điều trị hiệu quả cho chứng đau lưng mãn tính.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('treatment')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'immunity', '/ɪˈmjuː.nə.t̬i/', '/ɪˈmjuː.nə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=immunity&type=2', 'NOUN', 'B2', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('immunity'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Khả năng miễn dịch', 'The ability of an organism to resist a particular infection or toxin.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('immunity')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Vaccines train your immune system to develop natural immunity against diseases.', 'Vắc-xin rèn luyện hệ thống miễn dịch của bạn để phát triển khả năng miễn dịch tự nhiên chống lại bệnh tật.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('immunity')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'nutrition', '/nuːˈtrɪʃ.ən/', '/nuːˈtrɪʃ.ən/', 'https://dict.youdao.com/dictvoice?audio=nutrition&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('nutrition'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Chế độ dinh dưỡng', 'The process of providing or obtaining the food necessary for health and growth.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('nutrition')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Proper nutrition and adequate hydration are fundamental for student energy.', 'Dinh dưỡng hợp lý và uống đủ nước là điều cơ bản để duy trì năng lượng cho học sinh.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('nutrition')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'wellness', '/ˈwel.nəs/', '/ˈwel.nəs/', 'https://dict.youdao.com/dictvoice?audio=wellness&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('wellness'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự khỏe mạnh toàn diện (thân - tâm)', 'The state of being in good health, especially as an actively pursued goal.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('wellness')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Daily meditation and yoga contribute significantly to mental wellness.', 'Thiền định và yoga hàng ngày đóng góp đáng kể vào sức khỏe tinh thần toàn diện.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('wellness')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'therapy', '/ˈθer.ə.pi/', '/ˈθer.ə.pi/', 'https://dict.youdao.com/dictvoice?audio=therapy&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('therapy'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Liệu pháp điều trị', 'Treatment intended to relieve or heal a disorder.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('therapy')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Speech therapy helps children improve their pronunciation and verbal fluency.', 'Liệu pháp ngôn ngữ giúp trẻ em cải thiện phát âm và sự lưu loát khi nói.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('therapy')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'hygiene', '/ˈhaɪ.dʒiːn/', '/ˈhaɪ.dʒiːn/', 'https://dict.youdao.com/dictvoice?audio=hygiene&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('hygiene'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Vệ sinh cá nhân/môi trường', 'Conditions or practices conducive to maintaining health and preventing disease.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('hygiene')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Good personal hygiene is the simplest way to prevent infectious illnesses.', 'Vệ sinh cá nhân tốt là cách đơn giản nhất để ngăn ngừa các bệnh truyền nhiễm.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('hygiene')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'recovery', '/rɪˈkʌv.ɚ.i/', '/rɪˈkʌv.ɚ.i/', 'https://dict.youdao.com/dictvoice?audio=recovery&type=2', 'NOUN', 'B1', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('recovery'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự hồi phục, bình phục', 'A return to a normal state of health, mind, or strength.', 1, 'NOUN', 'health'
FROM content.words w WHERE LOWER(w.word) = LOWER('recovery')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The patient made a full and speedy recovery after the minor surgery.', 'Bệnh nhân đã hồi phục hoàn toàn và nhanh chóng sau ca tiểu phẫu.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('recovery')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 5: environment
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'ecosystem', '/ˈiː.koʊˌsɪs.təm/', '/ˈiː.koʊˌsɪs.təm/', 'https://dict.youdao.com/dictvoice?audio=ecosystem&type=2', 'NOUN', 'B2', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('ecosystem'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hệ sinh thái tự nhiên', 'A biological community of interacting organisms and their physical environment.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('ecosystem')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Coral reefs are among the most diverse marine ecosystems on our planet.', 'Rạn san hô là một trong những hệ sinh thái biển đa dạng nhất trên hành tinh của chúng ta.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('ecosystem')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'biodiversity', '/ˌbaɪ.oʊ.daɪˈvɝː.sə.t̬i/', '/ˌbaɪ.oʊ.daɪˈvɝː.sə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=biodiversity&type=2', 'NOUN', 'B2', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('biodiversity'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Đa dạng sinh học', 'The variety of life in the world or in a particular habitat or ecosystem.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('biodiversity')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Protecting biodiversity is vital for maintaining ecological balance.', 'Bảo vệ sự đa dạng sinh học là điều sống còn để duy trì sự cân bằng sinh thái.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('biodiversity')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'conservation', '/ˌkɑːn.sɚˈveɪ.ʃən/', '/ˌkɑːn.sɚˈveɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=conservation&type=2', 'NOUN', 'B1', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('conservation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự bảo tồn, giữ gìn thiên nhiên', 'The prevention of wasteful use of a resource or protecting natural habitats.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('conservation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Wildlife conservation programs safeguard endangered species from extinction.', 'Các chương trình bảo tồn động vật hoang dã bảo vệ các loài có nguy cơ tuyệt chủng khỏi họa diệt vong.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('conservation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'pollution', '/pəˈluː.ʃən/', '/pəˈluː.ʃən/', 'https://dict.youdao.com/dictvoice?audio=pollution&type=2', 'NOUN', 'A2', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('pollution'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự ô nhiễm môi trường', 'The presence in or introduction into the environment of a substance with harmful effects.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('pollution')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Reducing plastic waste helps combat severe ocean pollution.', 'Giảm rác thải nhựa giúp chống lại tình trạng ô nhiễm đại dương nghiêm trọng.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('pollution')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'sustainability', '/səˌsteɪ.nəˈbɪl.ə.t̬i/', '/səˌsteɪ.nəˈbɪl.ə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=sustainability&type=2', 'NOUN', 'B2', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('sustainability'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Tính bền vững, phát triển lâu dài', 'The ability to be maintained at a certain rate or level without exhausting natural resources.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('sustainability')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Modern businesses prioritize environmental sustainability in their packaging.', 'Các doanh nghiệp hiện đại ưu tiên tính bền vững môi trường trong bao bì sản phẩm của họ.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('sustainability')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'renewable', '/rɪˈnuː.ə.bəl/', '/rɪˈnuː.ə.bəl/', 'https://dict.youdao.com/dictvoice?audio=renewable&type=2', 'ADJECTIVE', 'B1', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('renewable'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Có thể tái tạo (năng lượng)', 'Capable of being replenished naturally within a human timescale.', 1, 'ADJECTIVE', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('renewable')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Solar and wind power are key sources of clean renewable energy.', 'Năng lượng mặt trời và gió là những nguồn năng lượng tái tạo sạch chủ chốt.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('renewable')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'climate', '/ˈklaɪ.mət/', '/ˈklaɪ.mət/', 'https://dict.youdao.com/dictvoice?audio=climate&type=2', 'NOUN', 'A2', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('climate'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Khí hậu thời tiết', 'The weather conditions prevailing in an area in general or over a long period.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('climate')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Global climate change affects agricultural production worldwide.', 'Biến đổi khí hậu toàn cầu ảnh hưởng đến sản xuất nông nghiệp trên toàn thế giới.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('climate')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'greenhouse', '/ˈɡriːn.haʊs/', '/ˈɡriːn.haʊs/', 'https://dict.youdao.com/dictvoice?audio=greenhouse&type=2', 'NOUN', 'B1', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('greenhouse'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hiệu ứng nhà kính / nhà kính', 'Relating to gases that trap heat in the atmosphere, warming the planet.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('greenhouse')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Reducing greenhouse gas emissions is a priority for global leaders.', 'Cắt giảm lượng khí thải nhà kính là ưu tiên hàng đầu của các nhà lãnh đạo toàn cầu.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('greenhouse')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'wildlife', '/ˈwaɪld.laɪf/', '/ˈwaɪld.laɪf/', 'https://dict.youdao.com/dictvoice?audio=wildlife&type=2', 'NOUN', 'B1', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('wildlife'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Động thực vật hoang dã', 'Wild animals collectively; the native fauna (and sometimes flora) of a region.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('wildlife')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'National parks provide a safe sanctuary for rare wildlife animals.', 'Các vườn quốc gia cung cấp một nơi trú ẩn an toàn cho các loài động vật hoang dã quý hiếm.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('wildlife')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'ecology', '/iˈkɑː.lə.dʒi/', '/iˈkɑː.lə.dʒi/', 'https://dict.youdao.com/dictvoice?audio=ecology&type=2', 'NOUN', 'B2', 5, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('ecology'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hệ sinh thái học, môi trường sinh thái', 'The branch of biology that deals with the relations of organisms to one another.', 1, 'NOUN', 'environment'
FROM content.words w WHERE LOWER(w.word) = LOWER('ecology')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Understanding forest ecology helps us restore degraded natural lands.', 'Hiểu biết về sinh thái rừng giúp chúng ta phục hồi những vùng đất tự nhiên bị suy thoái.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('ecology')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 6: food-beverage
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'ingredient', '/ɪnˈɡriː.di.ənt/', '/ɪnˈɡriː.di.ənt/', 'https://dict.youdao.com/dictvoice?audio=ingredient&type=2', 'NOUN', 'B1', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('ingredient'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Nguyên liệu nấu ăn', 'Any of the foods or substances that are combined to make a particular dish.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('ingredient')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Fresh herbs and garlic are essential ingredients in traditional Pho broth.', 'Rau thơm tươi và tỏi là những nguyên liệu thiết yếu trong nước dùng Phở truyền thống.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('ingredient')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'delicacy', '/ˈdel.ə.kə.si/', '/ˈdel.ə.kə.si/', 'https://dict.youdao.com/dictvoice?audio=delicacy&type=2', 'NOUN', 'B2', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('delicacy'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Món ăn đặc sản, sơn hào hải vị', 'Something delightful or pleasing, especially a choice food considered rare or expensive.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('delicacy')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Spring rolls are a famous culinary delicacy of Vietnamese cuisine.', 'Nem rán là một món đặc sản ẩm thực nổi tiếng của ẩm thực Việt Nam.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('delicacy')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'appetizer', '/ˈæp.ə.taɪ.zɚ/', '/ˈæp.ə.taɪ.zɚ/', 'https://dict.youdao.com/dictvoice?audio=appetizer&type=2', 'NOUN', 'B1', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('appetizer'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Món khai vị', 'A small dish of food or a drink taken before a meal to stimulate the appetite.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('appetizer')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'We ordered a plate of garlic bread and chicken salad as our appetizer.', 'Chúng tôi gọi một đĩa bánh mì bơ tỏi và salad gà làm món khai vị.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('appetizer')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'beverage', '/ˈbev.ɚ.ɪdʒ/', '/ˈbev.ɚ.ɪdʒ/', 'https://dict.youdao.com/dictvoice?audio=beverage&type=2', 'NOUN', 'B1', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('beverage'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Đồ uống, thức uống các loại', 'A drink, especially one other than water.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('beverage')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Hot tea and fresh fruit juices are popular beverages in summer.', 'Trà nóng và nước ép trái cây tươi là những loại đồ uống phổ biến trong mùa hè.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('beverage')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'vegetarian', '/ˌvedʒ.əˈter.i.ən/', '/ˌvedʒ.əˈter.i.ən/', 'https://dict.youdao.com/dictvoice?audio=vegetarian&type=2', 'NOUN', 'A2', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('vegetarian'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Người ăn chay / món ăn chay', 'A person who does not eat meat or fish, or relating to such a diet.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('vegetarian')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The Italian restaurant offers a wide variety of delicious vegetarian dishes.', 'Nhà hàng Ý cung cấp nhiều món ăn chay thơm ngon đa dạng.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('vegetarian')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'recipe', '/ˈres.ə.pi/', '/ˈres.ə.pi/', 'https://dict.youdao.com/dictvoice?audio=recipe&type=2', 'NOUN', 'A2', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('recipe'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Công thức nấu ăn', 'A set of instructions for preparing a particular dish, including a list of ingredients.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('recipe')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'My grandmother shared her secret recipe for homemade braised beef.', 'Bà tôi đã chia sẻ công thức bí truyền cho món bò kho tự làm tại nhà.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('recipe')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'cuisine', '/kwɪˈziːn/', '/kwɪˈziːn/', 'https://dict.youdao.com/dictvoice?audio=cuisine&type=2', 'NOUN', 'B1', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('cuisine'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Nền ẩm thực, phong cách nấu nướng', 'A style or method of cooking, especially as characteristic of a particular country or region.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('cuisine')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Vietnamese cuisine is celebrated worldwide for its balance of fresh herbs and flavors.', 'Ẩm thực Việt Nam được ca ngợi trên toàn thế giới nhờ sự cân bằng giữa rau thơm tươi và các hương vị.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('cuisine')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'banquet', '/ˈbæŋ.kwət/', '/ˈbæŋ.kwət/', 'https://dict.youdao.com/dictvoice?audio=banquet&type=2', 'NOUN', 'B2', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('banquet'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Bữa tiệc lớn, yến tiệc trang trọng', 'An elaborate and formal evening meal for many people, often followed by speeches.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('banquet')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The royal banquet was held to honor the outstanding international scholars.', 'Bữa yến tiệc hoàng gia được tổ chức để vinh danh các học giả quốc tế xuất sắc.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('banquet')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'flavour', '/ˈfleɪ.vɚ/', '/ˈfleɪ.vɚ/', 'https://dict.youdao.com/dictvoice?audio=flavour&type=2', 'NOUN', 'A2', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('flavour'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hương vị đặc trưng của món ăn', 'The distinctive taste of a food or drink.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('flavour')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'This coconut ice cream has a rich, refreshing tropical flavour.', 'Kem dừa này có hương vị nhiệt đới béo ngậy và tươi mát.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('flavour')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'dessert', '/dɪˈzɝːt/', '/dɪˈzɝːt/', 'https://dict.youdao.com/dictvoice?audio=dessert&type=2', 'NOUN', 'A2', 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('dessert'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Món tráng miệng sau bữa ăn', 'The sweet course eaten at the end of a meal.', 1, 'NOUN', 'food-beverage'
FROM content.words w WHERE LOWER(w.word) = LOWER('dessert')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'For dessert, we enjoyed fresh mango sticky rice with coconut milk.', 'Về món tráng miệng, chúng tôi đã thưởng thức xôi xoài tươi với nước cốt dừa.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('dessert')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 7: education
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'curriculum', '/kəˈrɪk.jə.ləm/', '/kəˈrɪk.jə.ləm/', 'https://dict.youdao.com/dictvoice?audio=curriculum&type=2', 'NOUN', 'B2', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('curriculum'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Chương trình giảng dạy, giáo trình', 'The subjects comprising a course of study in a school or college.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('curriculum')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The English curriculum follows international CEFR standards from A1 to C1.', 'Chương trình giảng dạy tiếng Anh tuân theo các tiêu chuẩn quốc tế CEFR từ A1 đến C1.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('curriculum')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'assignment', '/əˈsaɪn.mənt/', '/əˈsaɪn.mənt/', 'https://dict.youdao.com/dictvoice?audio=assignment&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('assignment'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Bài tập, nhiệm vụ được giao', 'A task or piece of work assigned to someone as part of a job or course of study.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('assignment')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Students must submit their written assignment before Friday midnight.', 'Học sinh phải nộp bài tập viết trước nửa đêm thứ Sáu.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('assignment')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'lecture', '/ˈlek.tʃɚ/', '/ˈlek.tʃɚ/', 'https://dict.youdao.com/dictvoice?audio=lecture&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('lecture'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Bài giảng, buổi thuyết trình học thuật', 'An educational talk to an audience, especially one of students in a university.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('lecture')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The professor delivered an insightful lecture on English phonetics.', 'Giáo sư đã có một bài giảng sâu sắc về ngữ âm tiếng Anh.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('lecture')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'scholarship', '/ˈskɑː.lɚ.ʃɪp/', '/ˈskɑː.lɚ.ʃɪp/', 'https://dict.youdao.com/dictvoice?audio=scholarship&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('scholarship'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Học bổng khuyến học', 'A grant or payment made to support a student education, awarded on the basis of achievement.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('scholarship')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'She was awarded a full scholarship to study computer science abroad.', 'Cô ấy đã được trao học bổng toàn phần để đi du học ngành khoa học máy tính.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('scholarship')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'graduation', '/ˌɡrædʒ.uˈeɪ.ʃən/', '/ˌɡrædʒ.uˈeɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=graduation&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('graduation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lễ tốt nghiệp, sự tốt nghiệp', 'The receiving or conferring of an academic degree or diploma.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('graduation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Family members gathered joyfully to celebrate her university graduation ceremony.', 'Các thành viên trong gia đình đã vui vẻ tề tựu để chúc mừng lễ tốt nghiệp đại học của cô ấy.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('graduation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'academic', '/ˌæk.əˈdem.ɪk/', '/ˌæk.əˈdem.ɪk/', 'https://dict.youdao.com/dictvoice?audio=academic&type=2', 'ADJECTIVE', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('academic'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Mang tính học thuật, giáo dục', 'Relating to education and scholarship.', 1, 'ADJECTIVE', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('academic')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Developing strong academic vocabulary is crucial for IELTS writing success.', 'Phát triển vốn từ vựng học thuật vững vàng là điều then chốt để thành công trong bài thi viết IELTS.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('academic')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'semester', '/səˈmes.tɚ/', '/səˈmes.tɚ/', 'https://dict.youdao.com/dictvoice?audio=semester&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('semester'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Học kỳ', 'A half-year term in a school or college, typically lasting for fifteen to eighteen weeks.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('semester')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The autumn semester begins in early September and concludes in January.', 'Học kỳ mùa thu bắt đầu vào đầu tháng Chín và kết thúc vào tháng Giêng.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('semester')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'tutorial', '/tuːˈtɔːr.i.əl/', '/tuːˈtɔːr.i.əl/', 'https://dict.youdao.com/dictvoice?audio=tutorial&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('tutorial'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Buổi hướng dẫn học, bài học phụ đạo', 'A period of tuition given by a tutor to an individual or very small group.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('tutorial')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The online video tutorial explains how to master English irregular verbs.', 'Bài hướng dẫn trực tuyến bằng video giải thích cách làm chủ các động từ bất quy tắc tiếng Anh.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('tutorial')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'discipline', '/ˈdɪs.ə.plɪn/', '/ˈdɪs.ə.plɪn/', 'https://dict.youdao.com/dictvoice?audio=discipline&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('discipline'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Kỷ luật, tính tự giác rèn luyện', 'The practice of training people to obey rules, using punishment or self-control.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('discipline')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Consistent daily study discipline leads to rapid English fluency.', 'Kỷ luật tự học đều đặn mỗi ngày sẽ mang lại sự trôi chảy tiếng Anh nhanh chóng.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('discipline')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'diploma', '/dɪˈploʊ.mə/', '/dɪˈploʊ.mə/', 'https://dict.youdao.com/dictvoice?audio=diploma&type=2', 'NOUN', 'B1', 7, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('diploma'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Bằng tốt nghiệp, chứng chỉ', 'A certificate awarded by an educational establishment showing successful completion of a course.', 1, 'NOUN', 'education'
FROM content.words w WHERE LOWER(w.word) = LOWER('diploma')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Upon passing the final examination, graduates receive an accredited diploma.', 'Sau khi vượt qua kỳ thi cuối khóa, học viên tốt nghiệp sẽ nhận được bằng chứng nhận chính thức.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('diploma')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 8: arts-entertainment
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'masterpiece', '/ˈmæs.tɚ.piːs/', '/ˈmæs.tɚ.piːs/', 'https://dict.youdao.com/dictvoice?audio=masterpiece&type=2', 'NOUN', 'B2', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('masterpiece'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Kiệt tác nghệ thuật', 'A work of outstanding artistry, skill, or workmanship.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('masterpiece')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Da Vinci Mona Lisa is universally acknowledged as a timeless masterpiece.', 'Bức họa Mona Lisa của Da Vinci được toàn cầu công nhận là một kiệt tác vượt thời gian.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('masterpiece')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'exhibition', '/ˌek.səˈbɪʃ.ən/', '/ˌek.səˈbɪʃ.ən/', 'https://dict.youdao.com/dictvoice?audio=exhibition&type=2', 'NOUN', 'B1', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('exhibition'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Cuộc triển lãm nghệ thuật', 'A public display of works of art or items of interest held in an art gallery.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('exhibition')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The museum is hosting an international photography exhibition this weekend.', 'Bảo tàng đang tổ chức một cuộc triển lãm nhiếp ảnh quốc tế vào cuối tuần này.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('exhibition')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'symphony', '/ˈsɪm.fə.ni/', '/ˈsɪm.fə.ni/', 'https://dict.youdao.com/dictvoice?audio=symphony&type=2', 'NOUN', 'B2', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('symphony'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Bản giao hưởng', 'An elaborate musical composition for full orchestra, typically in four movements.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('symphony')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The orchestra performed Beethoven Ninth Symphony with breathtaking emotion.', 'Dàn nhạc giao hưởng đã trình diễn Bản giao hưởng số 9 của Beethoven với cảm xúc thăng hoa nghẹt thở.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('symphony')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'rehearsal', '/rɪˈhɝː.səl/', '/rɪˈhɝː.səl/', 'https://dict.youdao.com/dictvoice?audio=rehearsal&type=2', 'NOUN', 'B2', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('rehearsal'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Buổi diễn tập, tập dượt', 'A practice or trial performance of a play or other work for later public performance.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('rehearsal')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The actors held an intense final rehearsal before opening night.', 'Các diễn viên đã tổ chức một buổi diễn tập cuối cùng căng thẳng trước đêm diễn mở màn.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('rehearsal')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'literature', '/ˈlɪt̬.ɚ.ə.tʃɚ/', '/ˈlɪt̬.ɚ.ə.tʃɚ/', 'https://dict.youdao.com/dictvoice?audio=literature&type=2', 'NOUN', 'B1', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('literature'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Văn học, tác phẩm văn chương', 'Written works, especially those considered of superior or lasting artistic merit.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('literature')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Reading English classic literature broadens your worldview and vocabulary richness.', 'Đọc văn học kinh điển tiếng Anh sẽ mở rộng thế giới quan và sự phong phú về từ vựng của bạn.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('literature')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'performance', '/pɚˈfɔːr.məns/', '/pɚˈfɔːr.məns/', 'https://dict.youdao.com/dictvoice?audio=performance&type=2', 'NOUN', 'B1', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('performance'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Màn trình diễn, buổi biểu diễn', 'An act of staging or presenting a play, concert, or other form of entertainment.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('performance')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The audience gave a standing ovation after her spellbinding piano performance.', 'Khán giả đã đứng dậy vỗ tay nhiệt liệt sau màn biểu diễn dương cầm đầy mê hoặc của cô.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('performance')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'portrait', '/ˈpɔːr.trət/', '/ˈpɔːr.trət/', 'https://dict.youdao.com/dictvoice?audio=portrait&type=2', 'NOUN', 'B1', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('portrait'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Bức chân dung', 'A painting, drawing, photograph, or engraving of a person, especially one depicting only the face.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('portrait')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The artist painted a lifelike oil portrait capturing her gentle smile.', 'Họa sĩ đã vẽ một bức chân dung sơn dầu sống động như thật ghi lại nụ cười dịu dàng của cô ấy.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('portrait')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'creativity', '/ˌkriː.eɪˈtɪv.ə.t̬i/', '/ˌkriː.eɪˈtɪv.ə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=creativity&type=2', 'NOUN', 'B1', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('creativity'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự sáng tạo, óc sáng tạo', 'The use of the imagination or original ideas, especially in the production of an artistic work.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('creativity')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Storytelling activities foster imagination and linguistic creativity among young learners.', 'Các hoạt động kể chuyện nuôi dưỡng trí tưởng tượng và sự sáng tạo ngôn ngữ ở những người học nhỏ tuổi.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('creativity')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'gallery', '/ˈɡæl.ɚ.i/', '/ˈɡæl.ɚ.i/', 'https://dict.youdao.com/dictvoice?audio=gallery&type=2', 'NOUN', 'A2', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('gallery'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phòng trưng bày tranh ảnh/nghệ thuật', 'A room or building for the display or sale of works of art.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('gallery')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'We spent a peaceful morning exploring contemporary paintings in the art gallery.', 'Chúng tôi đã dành một buổi sáng yên bình khám phá các bức tranh đương đại trong phòng trưng bày nghệ thuật.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('gallery')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'melody', '/ˈmel.ə.di/', '/ˈmel.ə.di/', 'https://dict.youdao.com/dictvoice?audio=melody&type=2', 'NOUN', 'A2', 8, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('melody'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Giai điệu âm nhạc ngọt ngào', 'A sequence of single notes that is musically satisfying; a tune.', 1, 'NOUN', 'arts-entertainment'
FROM content.words w WHERE LOWER(w.word) = LOWER('melody')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The sweet acoustic melody of the guitar calmed everyone in the room.', 'Giai điệu mộc mạc ngọt ngào của cây đàn guitar đã làm dịu lòng tất cả mọi người trong phòng.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('melody')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 9: sports-fitness
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'championship', '/ˈtʃæm.pi.ən.ʃɪp/', '/ˈtʃæm.pi.ən.ʃɪp/', 'https://dict.youdao.com/dictvoice?audio=championship&type=2', 'NOUN', 'B1', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('championship'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Giải vô địch thể thao', 'A contest for the position of champion in a sport or game.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('championship')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The national football team won the regional championship trophy proudly.', 'Đội tuyển bóng đá quốc gia đã tự hào nâng cao chiếc cúp giải vô địch khu vực.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('championship')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'athlete', '/ˈæθ.liːt/', '/ˈæθ.liːt/', 'https://dict.youdao.com/dictvoice?audio=athlete&type=2', 'NOUN', 'A2', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('athlete'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Vận động viên thể thao', 'A person who is proficient in sports and other forms of physical exercise.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('athlete')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Professional athletes follow rigorous daily training and strict nutritional schedules.', 'Các vận động viên chuyên nghiệp tuân theo lịch tập luyện nghiêm ngặt và chế độ dinh dưỡng khắt khe hàng ngày.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('athlete')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'endurance', '/ɪnˈdʊr.əns/', '/ɪnˈdʊr.əns/', 'https://dict.youdao.com/dictvoice?audio=endurance&type=2', 'NOUN', 'B2', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('endurance'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sức bền bỉ, khả năng chịu đựng', 'The fact or power of enduring an unpleasant or difficult process or situation.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('endurance')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Long-distance running builds cardiovascular strength and exceptional mental endurance.', 'Chạy đường dài giúp xây dựng sức mạnh tim mạch và sức bền tinh thần phi thường.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('endurance')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'stamina', '/ˈstæm.ə.nə/', '/ˈstæm.ə.nə/', 'https://dict.youdao.com/dictvoice?audio=stamina&type=2', 'NOUN', 'B2', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('stamina'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Thể lực dồi dào, sinh lực', 'The ability to sustain prolonged physical or mental effort.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('stamina')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Regular aerobic workouts boost your daily energy and physical stamina.', 'Tập luyện thể dục nhịp điệu thường xuyên sẽ tăng cường năng lượng hàng ngày và thể lực dồi dào của bạn.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('stamina')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'gymnastics', '/dʒɪmˈnæs.tɪks/', '/dʒɪmˈnæs.tɪks/', 'https://dict.youdao.com/dictvoice?audio=gymnastics&type=2', 'NOUN', 'A2', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('gymnastics'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Môn thể dục dụng cụ', 'Exercises developing or displaying physical agility and coordination.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('gymnastics')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Gymnastics demands remarkable flexibility, body balance, and dedication.', 'Thể dục dụng cụ đòi hỏi sự dẻo dai đáng kinh ngạc, khả năng giữ thăng bằng cơ thể và sự cống hiến.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('gymnastics')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'marathon', '/ˈmær.ə.θɑːn/', '/ˈmær.ə.θɑːn/', 'https://dict.youdao.com/dictvoice?audio=marathon&type=2', 'NOUN', 'B1', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('marathon'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Cuộc thi chạy cự ly dài ma-ra-tông', 'A long-distance running race with an official distance of 42.195 kilometers.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('marathon')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Thousands of runners from around the world joined the annual city marathon.', 'Hàng ngàn vận động viên chạy bộ từ khắp nơi trên thế giới đã tham gia cuộc thi marathon thường niên của thành phố.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('marathon')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'stadium', '/ˈsteɪ.di.əm/', '/ˈsteɪ.di.əm/', 'https://dict.youdao.com/dictvoice?audio=stadium&type=2', 'NOUN', 'A2', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('stadium'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sân vận động', 'A sports arena with tiers of seats for spectators.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('stadium')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Over fifty thousand enthusiastic spectators packed into the stadium for the final.', 'Hơn năm mươi ngàn khán giả nhiệt tình đã lấp đầy sân vận động để theo dõi trận chung kết.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('stadium')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'referee', '/ˌref.əˈriː/', '/ˌref.əˈriː/', 'https://dict.youdao.com/dictvoice?audio=referee&type=2', 'NOUN', 'B1', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('referee'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Trọng tài điều khiển trận đấu', 'An official who watches a game or match closely to ensure that the rules are adhered to.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('referee')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The referee made a fair decision following a video review of the foul.', 'Trọng tài đã đưa ra quyết định công bằng sau khi xem lại băng hình video về pha phạm lỗi.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('referee')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'tournament', '/ˈtʊr.nə.mənt/', '/ˈtʊr.nə.mənt/', 'https://dict.youdao.com/dictvoice?audio=tournament&type=2', 'NOUN', 'B1', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('tournament'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Giải đấu thể thao', 'A series of contests between a number of competitors, competing for an overall prize.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('tournament')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Our school basketball team qualified for the national youth tournament.', 'Đội bóng rổ trường chúng tôi đã xuất sắc giành quyền tham gia giải đấu trẻ toàn quốc.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('tournament')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'workout', '/ˈwɝːk.aʊt/', '/ˈwɝːk.aʊt/', 'https://dict.youdao.com/dictvoice?audio=workout&type=2', 'NOUN', 'A2', 9, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('workout'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Buổi tập luyện thể dục thể thao', 'A session of vigorous physical exercise or training.', 1, 'NOUN', 'sports-fitness'
FROM content.words w WHERE LOWER(w.word) = LOWER('workout')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'A thirty-minute morning workout keeps you alert and energetic throughout the workday.', 'Một buổi tập thể dục buổi sáng ba mươi phút giúp bạn luôn tỉnh táo và tràn đầy năng lượng suốt ngày làm việc.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('workout')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 10: science
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'experiment', '/ɪkˈsper.ə.mənt/', '/ɪkˈsper.ə.mənt/', 'https://dict.youdao.com/dictvoice?audio=experiment&type=2', 'NOUN', 'A2', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('experiment'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Thí nghiệm khoa học', 'A scientific procedure undertaken to make a discovery, test a hypothesis, or demonstrate a known fact.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('experiment')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Students conducted a fascinating chemistry experiment in the laboratory.', 'Các học sinh đã tiến hành một thí nghiệm hóa học thú vị trong phòng thí nghiệm.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('experiment')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'hypothesis', '/haɪˈpɑː.θə.sɪs/', '/haɪˈpɑː.θə.sɪs/', 'https://dict.youdao.com/dictvoice?audio=hypothesis&type=2', 'NOUN', 'B2', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('hypothesis'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Giả thuyết khoa học', 'A supposition or proposed explanation made on the basis of limited evidence as a starting point for further investigation.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('hypothesis')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Scientists formulated a novel hypothesis regarding oceanic climate currents.', 'Các nhà khoa học đã xây dựng một giả thuyết mới liên quan đến các dòng hải lưu đại dương.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('hypothesis')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'laboratory', '/ˈlæb.rə.tɔːr.i/', '/ˈlæb.rə.tɔːr.i/', 'https://dict.youdao.com/dictvoice?audio=laboratory&type=2', 'NOUN', 'B1', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('laboratory'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phòng thí nghiệm', 'A room or building equipped for scientific experiments, research, or teaching.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('laboratory')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The medical laboratory is equipped with state-of-the-art diagnostic microscopes.', 'Phòng thí nghiệm y tế được trang bị kính hiển vi chẩn đoán tối tân nhất.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('laboratory')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'discovery', '/dɪˈskʌv.ɚ.i/', '/dɪˈskʌv.ɚ.i/', 'https://dict.youdao.com/dictvoice?audio=discovery&type=2', 'NOUN', 'B1', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('discovery'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phát hiện mới, sự khám phá', 'The action or process of discovering or being discovered.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('discovery')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The discovery of penicillin revolutionized modern healthcare and antibiotic medicine.', 'Phát hiện ra penicillin đã cách mạng hóa nền y tế hiện đại và thuốc kháng sinh.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('discovery')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'innovation', '/ˌɪn.əˈveɪ.ʃən/', '/ˌɪn.əˈveɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=innovation&type=2', 'NOUN', 'B2', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('innovation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự đổi mới, sáng kiến cải tiến', 'The action or process of innovating; a new method, idea, or product.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('innovation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Technological innovation drives sustainable economic and social advancement.', 'Đổi mới công nghệ thúc đẩy sự tiến bộ kinh tế và xã hội bền vững.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('innovation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'molecule', '/ˈmɑː.lə.kjuːl/', '/ˈmɑː.lə.kjuːl/', 'https://dict.youdao.com/dictvoice?audio=molecule&type=2', 'NOUN', 'B2', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('molecule'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phân tử hóa học', 'A group of atoms bonded together, representing the smallest fundamental unit of a chemical compound.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('molecule')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'A water molecule consists of two hydrogen atoms bonded to one oxygen atom.', 'Một phân tử nước bao gồm hai nguyên tử hydro liên kết với một nguyên tử oxy.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('molecule')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'universe', '/ˈjuː.nə.vɝːs/', '/ˈjuː.nə.vɝːs/', 'https://dict.youdao.com/dictvoice?audio=universe&type=2', 'NOUN', 'B1', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('universe'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Vũ trụ bao la', 'All existing matter and space considered as a whole; the cosmos.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('universe')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Astronomers use powerful space telescopes to explore distant galaxies across the universe.', 'Các nhà thiên văn học sử dụng kính viễn vọng không gian mạnh mẽ để khám phá các thiên hà xa xôi trong vũ trụ.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('universe')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'gravity', '/ˈɡræv.ə.t̬i/', '/ˈɡræv.ə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=gravity&type=2', 'NOUN', 'B1', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('gravity'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Trọng lực, lực hấp dẫn', 'The force that attracts a body toward the center of the earth, or toward any other physical body having mass.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('gravity')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Earth gravity keeps our atmosphere secure and causes objects to fall downward.', 'Trọng lực của Trái Đất giữ cho bầu khí quyển của chúng ta ổn định và khiến các vật thể rơi xuống phía dưới.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('gravity')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'evolution', '/ˌev.əˈluː.ʃən/', '/ˌev.əˈluː.ʃən/', 'https://dict.youdao.com/dictvoice?audio=evolution&type=2', 'NOUN', 'B2', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('evolution'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự tiến hóa sinh học', 'The process by which different kinds of living organisms are believed to have developed from earlier forms.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('evolution')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Darwin theory of evolution explains how species adapt naturally to environmental shifts.', 'Thuyết tiến hóa của Darwin giải thích cách các loài sinh vật thích nghi tự nhiên với những biến chuyển của môi trường.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('evolution')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'astronomy', '/əˈstrɑː.nə.mi/', '/əˈstrɑː.nə.mi/', 'https://dict.youdao.com/dictvoice?audio=astronomy&type=2', 'NOUN', 'B2', 10, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('astronomy'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Ngành thiên văn học', 'The branch of science which deals with celestial objects, space, and the physical universe as a whole.', 1, 'NOUN', 'science'
FROM content.words w WHERE LOWER(w.word) = LOWER('astronomy')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Studying astronomy inspires humanity to explore mysterious cosmic wonders.', 'Học thiên văn học truyền cảm hứng cho nhân loại khám phá những điều kỳ diệu bí ẩn của vũ trụ.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('astronomy')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 11: daily-life
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'conversation', '/ˌkɑːn.vɚˈseɪ.ʃən/', '/ˌkɑːn.vɚˈseɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=conversation&type=2', 'NOUN', 'A2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('conversation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Cuộc trò chuyện, đàm thoại', 'A talk, especially an informal one, between two or more people.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('conversation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Engaging in daily English conversation helps you overcome hesitation and build confidence.', 'Tham gia trò chuyện tiếng Anh hàng ngày giúp bạn vượt qua sự ngập ngừng và xây dựng sự tự tin.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('conversation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'routine', '/ruːˈtiːn/', '/ruːˈtiːn/', 'https://dict.youdao.com/dictvoice?audio=routine&type=2', 'NOUN', 'A2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('routine'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Thói quen sinh hoạt hàng ngày', 'A sequence of actions regularly followed; a fixed program.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('routine')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'My morning routine includes reading ten pages of a book and drinking warm tea.', 'Thói quen buổi sáng của tôi bao gồm việc đọc mười trang sách và uống trà ấm.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('routine')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'lifestyle', '/ˈlaɪf.staɪl/', '/ˈlaɪf.staɪl/', 'https://dict.youdao.com/dictvoice?audio=lifestyle&type=2', 'NOUN', 'A2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('lifestyle'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lối sống, phong cách sống', 'The manner in which a person or group of people lives.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('lifestyle')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Adopting an active and mindful lifestyle improves both physical vitality and mental clarity.', 'Áp dụng một lối sống năng động và chánh niệm sẽ cải thiện cả thể chất và sự minh mẫn của tinh thần.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('lifestyle')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'gratitude', '/ˈɡræt̬.ə.tuːd/', '/ˈɡræt̬.ə.tuːd/', 'https://dict.youdao.com/dictvoice?audio=gratitude&type=2', 'NOUN', 'B2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('gratitude'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lòng biết ơn, sự tri ân', 'The quality of being thankful; readiness to show appreciation and to return kindness.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('gratitude')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Expressing sincere gratitude to mentors and family strengthens mutual bonds.', 'Bày tỏ lòng biết ơn chân thành tới những người thầy và gia đình sẽ thắt chặt các mối quan hệ đôi bên.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('gratitude')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'empathy', '/ˈem.pə.θi/', '/ˈem.pə.θi/', 'https://dict.youdao.com/dictvoice?audio=empathy&type=2', 'NOUN', 'B2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('empathy'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự thấu cảm, đồng cảm', 'The ability to understand and share the feelings of another.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('empathy')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Developing deep empathy allows us to communicate harmoniously in diverse societies.', 'Phát triển sự thấu cảm sâu sắc cho phép chúng ta giao tiếp hòa thuận trong một xã hội đa dạng.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('empathy')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'appointment', '/əˈpɔɪnt.mənt/', '/əˈpɔɪnt.mənt/', 'https://dict.youdao.com/dictvoice?audio=appointment&type=2', 'NOUN', 'A2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('appointment'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Cuộc hẹn đã lên lịch', 'An arrangement to meet someone at a particular time and place.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('appointment')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'I have an important medical check-up appointment scheduled for tomorrow morning.', 'Tôi có một cuộc hẹn khám sức khỏe quan trọng được xếp lịch vào sáng mai.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('appointment')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'kindness', '/ˈkaɪnd.nəs/', '/ˈkaɪnd.nəs/', 'https://dict.youdao.com/dictvoice?audio=kindness&type=2', 'NOUN', 'A2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('kindness'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lòng tốt, sự tử tế', 'The quality of being friendly, generous, and considerate.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('kindness')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'A simple act of kindness can brighten someone entire challenging day.', 'Một hành động tử tế đơn giản có thể thắp sáng cả một ngày khó khăn của ai đó.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('kindness')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'schedule', '/ˈskedʒ.uːl/', '/ˈskedʒ.uːl/', 'https://dict.youdao.com/dictvoice?audio=schedule&type=2', 'NOUN', 'A2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('schedule'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lịch trình, thời gian biểu', 'A plan for carrying out a process or procedure, giving lists of intended events and times.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('schedule')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Organizing your study schedule effectively prevents stress before exams.', 'Sắp xếp thời gian biểu học tập hiệu quả sẽ giúp ngăn ngừa căng thẳng trước các kỳ thi.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('schedule')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'recreation', '/ˌrek.riˈeɪ.ʃən/', '/ˌrek.riˈeɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=recreation&type=2', 'NOUN', 'B1', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('recreation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Hoạt động thư giãn, giải trí', 'Activity done for enjoyment when one is not working.', 1, 'NOUN', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('recreation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Parks and riverside walks provide welcoming open spaces for public recreation.', 'Công viên và đường dạo bộ ven sông cung cấp những không gian mở thân thiện cho các hoạt động giải trí công cộng.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('recreation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'polite', '/pəˈlaɪt/', '/pəˈlaɪt/', 'https://dict.youdao.com/dictvoice?audio=polite&type=2', 'ADJECTIVE', 'A2', 11, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('polite'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lịch sự, lễ phép', 'Having or showing behavior that is respectful and considerate of other people.', 1, 'ADJECTIVE', 'daily-life'
FROM content.words w WHERE LOWER(w.word) = LOWER('polite')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'It is always polite to say please and thank you when requesting assistance.', 'Luôn là lịch sự khi nói làm ơn và cảm ơn khi yêu cầu sự giúp đỡ.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('polite')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Chu de 12: society
INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'tradition', '/trəˈdɪʃ.ən/', '/trəˈdɪʃ.ən/', 'https://dict.youdao.com/dictvoice?audio=tradition&type=2', 'NOUN', 'A2', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('tradition'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Truyền thống văn hóa', 'The transmission of customs or beliefs from generation to generation.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('tradition')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Wearing the Ao Dai during Tet holiday is a cherished Vietnamese cultural tradition.', 'Mặc áo dài vào dịp Tết là một truyền thống văn hóa đáng trân trọng của người Việt.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('tradition')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'heritage', '/ˈher.ə.t̬ɪdʒ/', '/ˈher.ə.t̬ɪdʒ/', 'https://dict.youdao.com/dictvoice?audio=heritage&type=2', 'NOUN', 'B2', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('heritage'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Di sản văn hóa / lịch sử', 'Property that is or may be inherited; valued objects and qualities such as historic buildings or cultural traditions.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('heritage')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Hoi An Ancient Town is recognized globally as an outstanding World Cultural Heritage site.', 'Phố cổ Hội An được công nhận trên toàn cầu là một Di sản Văn hóa Thế giới nổi bật.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('heritage')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'diversity', '/daɪˈvɝː.sə.t̬i/', '/daɪˈvɝː.sə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=diversity&type=2', 'NOUN', 'B2', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('diversity'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Sự đa dạng (văn hóa, chủng tộc)', 'The state of being diverse; a range of different things or people.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('diversity')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Cultural diversity fosters creative perspectives and international friendship.', 'Sự đa dạng văn hóa nuôi dưỡng những góc nhìn sáng tạo và tình hữu nghị quốc tế.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('diversity')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'civilization', '/ˌsɪv.əl.əˈzeɪ.ʃən/', '/ˌsɪv.əl.əˈzeɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=civilization&type=2', 'NOUN', 'B2', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('civilization'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Nền văn minh nhân loại', 'The stage of human social and cultural development and organization considered most advanced.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('civilization')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Ancient civilizations along major river valleys laid the foundation for modern science.', 'Các nền văn minh cổ đại dọc theo các thung lũng sông lớn đã đặt nền móng cho khoa học hiện đại.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('civilization')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'ceremony', '/ˈser.ə.mə.ni/', '/ˈser.ə.mə.ni/', 'https://dict.youdao.com/dictvoice?audio=ceremony&type=2', 'NOUN', 'B1', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('ceremony'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Nghi lễ, buổi lễ trang trọng', 'A formal event held on a special occasion of a cultural or religious nature.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('ceremony')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The opening ceremony of the Olympic Games fascinated millions of global viewers.', 'Lễ khai mạc Thế vận hội Olympic đã làm mê hoặc hàng triệu người xem trên toàn cầu.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('ceremony')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'generation', '/ˌdʒen.əˈreɪ.ʃən/', '/ˌdʒen.əˈreɪ.ʃən/', 'https://dict.youdao.com/dictvoice?audio=generation&type=2', 'NOUN', 'B1', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('generation'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Thế hệ con người', 'All of the people born and living at about the same time, regarded collectively.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('generation')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The younger generation embraces technology to solve urgent environmental challenges.', 'Thế hệ trẻ đón nhận công nghệ để giải quyết các thách thức môi trường cấp bách.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('generation')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'community', '/kəˈmjuː.nə.t̬i/', '/kəˈmjuː.nə.t̬i/', 'https://dict.youdao.com/dictvoice?audio=community&type=2', 'NOUN', 'A2', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('community'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Cộng đồng dân cư', 'A group of people living in the same place or having a particular characteristic in common.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('community')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Volunteers organized a charity event to assist underprivileged community members.', 'Các tình nguyện viên đã tổ chức một sự kiện từ thiện để hỗ trợ những thành viên có hoàn cảnh khó khăn trong cộng đồng.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('community')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'custom', '/ˈkʌs.təm/', '/ˈkʌs.təm/', 'https://dict.youdao.com/dictvoice?audio=custom&type=2', 'NOUN', 'B1', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('custom'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Phong tục tập quán', 'A widely accepted way of behaving or doing something that is specific to a society or place.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('custom')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Giving red lucky money envelopes to children is a popular New Year custom.', 'Tặng phong bao lì xì đỏ cho trẻ em là một phong tục năm mới phổ biến.', 'medium', 'B1', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('custom')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'citizenship', '/ˈsɪt̬.ə.zən.ʃɪp/', '/ˈsɪt̬.ə.zən.ʃɪp/', 'https://dict.youdao.com/dictvoice?audio=citizenship&type=2', 'NOUN', 'B2', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('citizenship'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Quyền công dân, tư cách công dân', 'The position or status of being a citizen of a particular country.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('citizenship')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'Global citizenship encourages young leaders to act responsibly for world peace.', 'Quyền công dân toàn cầu khuyến khích các nhà lãnh đạo trẻ hành động có trách nhiệm vì hòa bình thế giới.', 'medium', 'B2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('citizenship')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

INSERT INTO content.words (word, ipa_us, ipa_uk, audio_us_url, part_of_speech, cefr_level, topic_id, is_system, is_approved)
SELECT 'festival', '/ˈfes.tə.vəl/', '/ˈfes.tə.vəl/', 'https://dict.youdao.com/dictvoice?audio=festival&type=2', 'NOUN', 'A2', 12, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM content.words WHERE LOWER(word) = LOWER('festival'));
INSERT INTO content.word_meanings (word_id, meaning_vi, meaning_en, sort_order, part_of_speech, domain)
SELECT w.id, 'Lễ hội văn hóa', 'A day or period of celebration, typically a religious or cultural one.', 1, 'NOUN', 'society'
FROM content.words w WHERE LOWER(w.word) = LOWER('festival')
AND NOT EXISTS (SELECT 1 FROM content.word_meanings m WHERE m.word_id = w.id);
INSERT INTO content.word_examples (word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, is_featured)
SELECT w.id, 'The Mid-Autumn Festival brings joyous lantern parades and delicious mooncakes for kids.', 'Tết Trung thu mang đến những đoàn rước đèn lồng vui tươi và những chiếc bánh trung thu thơm ngon cho các em nhỏ.', 'medium', 'A2', 'SYSTEM', TRUE
FROM content.words w WHERE LOWER(w.word) = LOWER('festival')
AND NOT EXISTS (SELECT 1 FROM content.word_examples e WHERE e.word_id = w.id);

-- Dong bo va tinh toan lai so luong tu vung cho toan bo cac chu de
UPDATE content.topics t SET word_count = (SELECT COUNT(*) FROM content.words w WHERE w.topic_id = t.id);