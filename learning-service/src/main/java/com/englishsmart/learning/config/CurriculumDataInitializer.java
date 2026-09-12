package com.englishsmart.learning.config;

import com.englishsmart.learning.entity.CurriculumChapter;
import com.englishsmart.learning.entity.CurriculumLesson;
import com.englishsmart.learning.entity.CurriculumUnit;
import com.englishsmart.learning.repository.CurriculumChapterRepository;
import com.englishsmart.learning.repository.CurriculumLessonRepository;
import com.englishsmart.learning.repository.CurriculumUnitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CurriculumDataInitializer implements CommandLineRunner {

    private final CurriculumChapterRepository chapterRepository;
    private final CurriculumUnitRepository unitRepository;
    private final CurriculumLessonRepository lessonRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (chapterRepository.count() > 0) {
            log.info("Curriculum data already exists in PostgreSQL database. Skipping seeding.");
            return;
        }

        log.info("Seeding initial curriculum chapters, units, and lessons into PostgreSQL database...");

        // ==========================================
        // CHAPTER 1: Giao Tiếp Cơ Bản & Đời Sống (A1 - A2)
        // ==========================================
        CurriculumChapter ch1 = chapterRepository.save(CurriculumChapter.builder()
                .chapterNumber(1)
                .titleVi("Chương 1: Giao Tiếp Cơ Bản & Đời Sống")
                .titleEn("Chapter 1: Everyday Basics")
                .descriptionVi("Nắm vững 150 mẫu câu giao tiếp căn bản trong đời sống hàng ngày.")
                .targetCefrLevel("A2")
                .isPremium(false)
                .totalXpReward(245)
                .status("IN_PROGRESS")
                .build());

        CurriculumUnit u1 = unitRepository.save(CurriculumUnit.builder()
                .chapter(ch1)
                .unitNumber(1)
                .unitCode("u-1")
                .titleVi("Unit 1: Chào Hỏi & Giới Thiệu Bản Thân")
                .titleEn("Unit 1: Basics & Greetings")
                .descriptionVi("Làm quen với các mẫu câu chào hỏi và tự giới thiệu bản thân chuẩn bản xứ.")
                .isPremium(false)
                .status("current")
                .iconType("star")
                .totalLessons(5)
                .completedLessons(2)
                .xpReward(50)
                .build());

        lessonRepository.save(CurriculumLesson.builder()
                .unit(u1)
                .lessonCode("u-1")
                .titleVi("Unit 1: Chào Hỏi & Tự Giới Thiệu Bản Thân")
                .titleEn("Unit 1: Basics & Introductions")
                .chapterTitleVi("Chương 1: Giao Tiếp Cơ Bản & Đời Sống")
                .cefrLevel("A1")
                .xpReward(30)
                .estimatedMin(10)
                .summaryVi("Học cách chào hỏi tự nhiên, giới thiệu tên tuổi, nghề nghiệp và xuất thân bằng tiếng Anh.")
                .grammarNotesJson("""
                [
                  {
                    "title": "1. Động Từ 'To Be' Trong Giới Thiệu",
                    "formula": "S + am / is / are + Name / Job / Nationality",
                    "explanation": "Dùng để giới thiệu danh tính, nghề nghiệp và quê quán. Viết tắt: I'm, He's, She's, They're.",
                    "examples": [
                      {"en": "I am Nam, and I am a software engineer.", "vi": "Tôi là Nam, và tôi là một kỹ sư phần mềm."},
                      {"en": "She is from Vietnam.", "vi": "Cô ấy đến từ Việt Nam."}
                    ]
                  },
                  {
                    "title": "2. Các Mẫu Câu Chào Hỏi Phổ Biến",
                    "formula": "Formal vs Informal Greetings",
                    "explanation": "Chào trang trọng: 'Good morning/afternoon', 'Pleased to meet you'. Thân mật: 'Hi there', 'How's it going?'",
                    "examples": [
                      {"en": "Nice to meet you! How are you doing today?", "vi": "Rất vui được gặp bạn! Hôm nay bạn thế nào?"}
                    ]
                  }
                ]
                """)
                .vocabularyListJson("""
                [
                  {"word": "Introduce", "ipa": "/ˌɪn.trəˈdjuːs/", "pos": "verb", "meaningVi": "Giới thiệu", "exampleEn": "Let me introduce myself.", "exampleVi": "Để tôi tự giới thiệu bản thân nhé."},
                  {"word": "Colleague", "ipa": "/ˈkɑː.liːɡ/", "pos": "noun", "meaningVi": "Đồng nghiệp", "exampleEn": "This is my new colleague, David.", "exampleVi": "Đây là đồng nghiệp mới của tôi, David."},
                  {"word": "Pleasure", "ipa": "/ˈpleʒ.ɚ/", "pos": "noun", "meaningVi": "Niềm vinh hạnh / niềm vui", "exampleEn": "It's a pleasure to meet you.", "exampleVi": "Rất vinh hạnh được gặp bạn."},
                  {"word": "Occupation", "ipa": "/ˌɑː.kjəˈpeɪ.ʃən/", "pos": "noun", "meaningVi": "Nghề nghiệp", "exampleEn": "What is your current occupation?", "exampleVi": "Nghề nghiệp hiện tại của bạn là gì?"}
                ]
                """)
                .dialoguesJson("""
                [
                  {"speaker": "Alex", "textEn": "Good morning! My name is Alex. Are you new here?", "textVi": "Chào buổi sáng! Tôi tên là Alex. Bạn là người mới đến đây à?"},
                  {"speaker": "Mai", "textEn": "Yes, nice to meet you, Alex! I'm Mai from the Marketing team.", "textVi": "Vâng, rất vui được gặp bạn, Alex! Tôi là Mai từ đội Marketing."},
                  {"speaker": "Alex", "textEn": "Welcome aboard! Let me know if you need any help settling in.", "textVi": "Chào mừng bạn gia nhập! Cứ nhắn tôi nếu bạn cần giúp đỡ làm quen nhé."}
                ]
                """)
                .practiceQuestionsJson("""
                [
                  {
                    "id": 1,
                    "questionText": "Chọn câu chào hỏi lịch sự nhất khi lần đầu gặp đối tác:",
                    "options": ["What's up buddy?", "It's a pleasure to meet you.", "Hey, who are you?", "See you later!"],
                    "correctAnswer": "It's a pleasure to meet you.",
                    "explanationVi": "'It's a pleasure to meet you' là lời chào trang trọng và lịch thiệp nhất khi gặp mặt đối tác lần đầu."
                  },
                  {
                    "id": 2,
                    "questionText": "Điền từ thích hợp: 'She _____ a talented graphic designer from Da Nang.'",
                    "options": ["is", "am", "are", "be"],
                    "correctAnswer": "is",
                    "explanationVi": "Chủ ngữ 'She' đi với động từ to be số ít là 'is'."
                  }
                ]
                """)
                .build());

        CurriculumUnit u2 = unitRepository.save(CurriculumUnit.builder()
                .chapter(ch1)
                .unitNumber(2)
                .unitCode("u-2")
                .titleVi("Unit 2: Gọi Đồ Ăn & Cà Phê")
                .titleEn("Unit 2: Dining & Ordering")
                .descriptionVi("Hội thoại gọi đồ uống tại quán cà phê và đặt bàn nhà hàng chuẩn Tây.")
                .isPremium(false)
                .status("unlocked")
                .iconType("grad")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(60)
                .build());

        lessonRepository.save(CurriculumLesson.builder()
                .unit(u2)
                .lessonCode("u-2")
                .titleVi("Unit 2: Gọi Đồ Ăn & Cà Phê")
                .titleEn("Unit 2: Dining & Ordering")
                .chapterTitleVi("Chương 1: Giao Tiếp Cơ Bản & Đời Sống")
                .cefrLevel("A2")
                .xpReward(30)
                .estimatedMin(12)
                .summaryVi("Tự tin gọi đồ uống tại quán cà phê, xem thực đơn và thanh toán hóa đơn bằng tiếng Anh.")
                .grammarNotesJson("""
                [
                  {
                    "title": "1. Cấu Trúc Yêu Cầu Lịch Sự Với 'Would like'",
                    "formula": "I would like (I'd like) + noun / to verb...",
                    "explanation": "'I would like' là cách nói lịch sự hơn 'I want' khi gọi món tại nhà hàng hoặc quán cafe.",
                    "examples": [
                      {"en": "I'd like a hot cappuccino with oat milk, please.", "vi": "Cho tôi một ly cappuccino nóng với sữa yến mạch, làm ơn."}
                    ]
                  },
                  {
                    "title": "2. Đặt Câu Hỏi Gọi Món Với 'Could I have...'",
                    "formula": "Could I have + noun, please?",
                    "explanation": "Dùng 'Could I have...' khi muốn xin hóa đơn, thêm đá hoặc nước lọc.",
                    "examples": [
                      {"en": "Could we have the bill, please?", "vi": "Làm ơn cho chúng tôi xin hóa đơn tính tiền nhé?"}
                    ]
                  }
                ]
                """)
                .vocabularyListJson("""
                [
                  {"word": "Beverage", "ipa": "/ˈbev.ɚ.ɪdʒ/", "pos": "noun", "meaningVi": "Đồ uống", "exampleEn": "Which beverage would you recommend?", "exampleVi": "Bạn gợi ý loại đồ uống nào?"},
                  {"word": "Appetizer", "ipa": "/ˈæp.ə.taɪ.zɚ/", "pos": "noun", "meaningVi": "Món khai vị", "exampleEn": "We ordered spring rolls as an appetizer.", "exampleVi": "Chúng tôi đã gọi nem rán làm món khai vị."},
                  {"word": "Receipt", "ipa": "/rɪˈsiːt/", "pos": "noun", "meaningVi": "Hóa đơn / Biên lai", "exampleEn": "Do you need a receipt for this purchase?", "exampleVi": "Bạn có cần biên lai cho đơn này không?"},
                  {"word": "Takeaway", "ipa": "/ˈteɪk.ə.weɪ/", "pos": "noun", "meaningVi": "Đồ mang về", "exampleEn": "Is this for here or takeaway?", "exampleVi": "Bạn dùng ở đây hay mang về?"}
                ]
                """)
                .dialoguesJson("""
                [
                  {"speaker": "Barista", "textEn": "Hi! What can I get started for you today?", "textVi": "Xin chào! Hôm nay tôi có thể làm món gì cho bạn?"},
                  {"speaker": "Customer", "textEn": "I'd like an iced Americano with less sugar, please.", "textVi": "Cho tôi một ly Americano đá ít đường nhé."},
                  {"speaker": "Barista", "textEn": "Sure thing! For here or to go?", "textVi": "Dạ vâng! Bạn dùng ở đây hay mang đi ạ?"},
                  {"speaker": "Customer", "textEn": "To go, please. And could I pay with Apple Pay?", "textVi": "Mang đi ạ. Và tôi có thể thanh toán qua Apple Pay được không?"}
                ]
                """)
                .practiceQuestionsJson("""
                [
                  {
                    "id": 1,
                    "questionText": "Cách nói nào sau đây lịch sự nhất khi gọi đồ uống?",
                    "options": ["Give me a coffee now!", "I want coffee.", "I'd like a latte, please.", "Coffee!"],
                    "correctAnswer": "I'd like a latte, please.",
                    "explanationVi": "'I'd like + món + please' là chuẩn mực gọi món lịch thiệp trong tiếng Anh."
                  }
                ]
                """)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch1)
                .unitNumber(3)
                .unitCode("u-3")
                .titleVi("Unit 3: Hỏi Đường & Du Lịch")
                .titleEn("Unit 3: Travel & Directions")
                .descriptionVi("Kỹ năng hỏi đường, sử dụng phương tiện công cộng và bắt taxi nước ngoài.")
                .isPremium(false)
                .status("unlocked")
                .iconType("book")
                .totalLessons(6)
                .completedLessons(0)
                .xpReward(70)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch1)
                .unitNumber(4)
                .unitCode("u-4")
                .titleVi("Unit 4: Mua Sắm & Mặc Cả")
                .titleEn("Unit 4: Shopping & Prices")
                .descriptionVi("Mẫu câu hỏi giá, mua sắm thời trang và đổi trả hàng hóa.")
                .isPremium(false)
                .status("unlocked")
                .iconType("speech")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(65)
                .build());

        // ==========================================
        // CHAPTER 2: Tiếng Anh Công Việc & Văn Phòng (B1)
        // ==========================================
        CurriculumChapter ch2 = chapterRepository.save(CurriculumChapter.builder()
                .chapterNumber(2)
                .titleVi("Chương 2: Tiếng Anh Công Việc & Văn Phòng")
                .titleEn("Chapter 2: Business & Workplace")
                .descriptionVi("Làm chủ giao tiếp công sở, thuyết trình dự án và thương thảo hợp đồng.")
                .targetCefrLevel("B1")
                .isPremium(false)
                .totalXpReward(355)
                .status("UNLOCKED")
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch2)
                .unitNumber(5)
                .unitCode("u-5")
                .titleVi("Unit 5: Phỏng Vấn Phản Xạ")
                .titleEn("Unit 5: Job Interviewing")
                .descriptionVi("Trả lời các câu hỏi phỏng vấn xin việc phổ biến bằng tiếng Anh tự tin.")
                .isPremium(false)
                .status("unlocked")
                .iconType("grad")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(80)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch2)
                .unitNumber(6)
                .unitCode("u-6")
                .titleVi("Unit 6: Họp Nhóm & Thuyết Trình")
                .titleEn("Unit 6: Meetings & Presentations")
                .descriptionVi("Cách nêu ý kiến, phản biện lịch sự và dẫn dắt cuộc họp chuyên nghiệp.")
                .isPremium(false)
                .status("unlocked")
                .iconType("speech")
                .totalLessons(6)
                .completedLessons(0)
                .xpReward(85)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch2)
                .unitNumber(7)
                .unitCode("u-7")
                .titleVi("Unit 7: Viết Email Thương Mại")
                .titleEn("Unit 7: Business Emails")
                .descriptionVi("Cấu trúc viết email chào hàng, báo cáo tiến độ và khiếu nại khách hàng.")
                .isPremium(true)
                .status("locked")
                .iconType("book")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(90)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch2)
                .unitNumber(8)
                .unitCode("u-8")
                .titleVi("Unit 8: Đàm Phán Hợp Đồng")
                .titleEn("Unit 8: Negotiations & Deals")
                .descriptionVi("Chiến thuật thương lượng giá cả, điều khoản thanh toán với đối tác quốc tế.")
                .isPremium(true)
                .status("locked")
                .iconType("crown")
                .totalLessons(6)
                .completedLessons(0)
                .xpReward(100)
                .build());

        // ==========================================
        // CHAPTER 3: Ngữ Pháp Chuyên Sâu & Luyện Nghe (B1 - B2)
        // ==========================================
        CurriculumChapter ch3 = chapterRepository.save(CurriculumChapter.builder()
                .chapterNumber(3)
                .titleVi("Chương 3: Ngữ Pháp Chuyên Sâu & Luyện Nghe")
                .titleEn("Chapter 3: Advanced Grammar & Listening")
                .descriptionVi("Củng cố vững chắc cấu trúc ngữ pháp nâng cao và kỹ năng nghe nói phản xạ tự nhiên.")
                .targetCefrLevel("B2")
                .isPremium(false)
                .totalXpReward(340)
                .status("UNLOCKED")
                .build());

        CurriculumUnit u9 = unitRepository.save(CurriculumUnit.builder()
                .chapter(ch3)
                .unitNumber(9)
                .unitCode("u-9")
                .titleVi("Unit 9: Thì Hiện Tại Hoàn Thành & Quá Khứ Đơn")
                .titleEn("Unit 9: Present Perfect vs Past Simple")
                .descriptionVi("Phân biệt rõ ràng mốc thời gian xác định và trải nghiệm không mốc thời gian.")
                .isPremium(false)
                .status("unlocked")
                .iconType("book")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(75)
                .build());

        lessonRepository.save(CurriculumLesson.builder()
                .unit(u9)
                .lessonCode("u-9")
                .titleVi("Unit 9: Thì Hiện Tại Hoàn Thành Trọng Điểm")
                .titleEn("Unit 9: Present Perfect Mastery")
                .chapterTitleVi("Chương 3: Ngữ Pháp Chuyên Sâu & Luyện Nghe")
                .cefrLevel("B1")
                .xpReward(30)
                .estimatedMin(15)
                .summaryVi("Thành thạo công thức, dấu hiệu nhận biết và cách ứng dụng thì Hiện Tại Hoàn Thành trong giao tiếp và kỳ thi.")
                .grammarNotesJson("""
                [
                  {
                    "title": "1. Công Thức Căn Bản",
                    "formula": "Subject + have / has + Past Participle (V3 / V-ed)",
                    "explanation": "Dùng để diễn tả một hành động đã xảy ra trong quá khứ nhưng kết quả hoặc ảnh hưởng vẫn còn liên quan mật thiết tới hiện tại.",
                    "examples": [
                      {"en": "I have lived in Hanoi for five years.", "vi": "Tôi đã sống ở Hà Nội được 5 năm (và hiện tại vẫn đang sống ở đây)."},
                      {"en": "She has already finished her quarterly project report.", "vi": "Cô ấy đã hoàn thành xong báo cáo dự án quý rồi."}
                    ]
                  },
                  {
                    "title": "2. Dấu Hiệu Nhận Biết Quan Trọng",
                    "formula": "Since + mốc thời gian / For + khoảng thời gian",
                    "explanation": "Các trạng từ chỉ tần suất & thời gian đặc trưng: already, yet, just, ever, never, recently, so far, up to now.",
                    "examples": [
                      {"en": "Have you ever traveled to Japan?", "vi": "Bạn đã từng du lịch tới Nhật Bản bao giờ chưa?"}
                    ]
                  }
                ]
                """)
                .vocabularyListJson("""
                [
                  {"word": "Experience", "ipa": "/ɪkˈspɪr.i.əns/", "pos": "noun", "meaningVi": "Kinh nghiệm, trải nghiệm", "exampleEn": "This trip was an unforgettable experience.", "exampleVi": "Chuyến đi này là một trải nghiệm không thể nào quên."},
                  {"word": "Achievement", "ipa": "/əˈtʃiːv.mənt/", "pos": "noun", "meaningVi": "Thành tựu, kết quả đạt được", "exampleEn": "Passing the exam is a great achievement.", "exampleVi": "Vượt qua kỳ thi là một thành tựu tuyệt vời."},
                  {"word": "Continuous", "ipa": "/kənˈtɪn.ju.əs/", "pos": "adj", "meaningVi": "Liên tục, không ngừng nghỉ", "exampleEn": "Continuous learning helps you grow fast.", "exampleVi": "Học hỏi liên tục giúp bạn phát triển nhanh chóng."},
                  {"word": "Milestone", "ipa": "/ˈmaɪl.stoʊn/", "pos": "noun", "meaningVi": "Cột mốc quan trọng", "exampleEn": "Completing this chapter marks a big milestone.", "exampleVi": "Hoàn thành chương này đánh dấu một cột mốc lớn."}
                ]
                """)
                .dialoguesJson("""
                [
                  {"speaker": "Teacher", "textEn": "Have you submitted your homework yet?", "textVi": "Em đã nộp bài tập về nhà chưa?"},
                  {"speaker": "Student", "textEn": "Yes, teacher! I have just uploaded it to the system.", "textVi": "Dạ rồi thưa thầy! Em vừa mới tải nó lên hệ thống rồi ạ."},
                  {"speaker": "Teacher", "textEn": "Great job! You have improved a lot this month.", "textVi": "Làm tốt lắm! Em đã tiến bộ rất nhiều trong tháng này."}
                ]
                """)
                .practiceQuestionsJson("""
                [
                  {
                    "id": 1,
                    "questionText": "She _____ to London three times this year.",
                    "options": ["has been", "was", "goes", "had been"],
                    "correctAnswer": "has been",
                    "explanationVi": "Dùng thì Hiện tại hoàn thành (has been) để diễn tả trải nghiệm đã xảy ra nhiều lần tính tới hiện tại."
                  },
                  {
                    "id": 2,
                    "questionText": "We haven't seen each other _____ 2020.",
                    "options": ["since", "for", "in", "from"],
                    "correctAnswer": "since",
                    "explanationVi": "'Since' đi kèm với mốc thời gian xác định trong quá khứ (năm 2020)."
                  }
                ]
                """)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch3)
                .unitNumber(10)
                .unitCode("u-10")
                .titleVi("Unit 10: Mệnh Đề Quan Hệ Rút Gọn")
                .titleEn("Unit 10: Reduced Relative Clauses")
                .descriptionVi("Sử dụng V-ing, V-ed và To-V để câu văn học thuật tự nhiên hơn.")
                .isPremium(false)
                .status("unlocked")
                .iconType("star")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(80)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch3)
                .unitNumber(11)
                .unitCode("u-11")
                .titleVi("Unit 11: Câu Bị Động & Thể Giả Định")
                .titleEn("Unit 11: Passive Voice & Conditionals")
                .descriptionVi("Nắm vững câu bị động kép và câu điều kiện loại hỗn hợp.")
                .isPremium(true)
                .status("locked")
                .iconType("grad")
                .totalLessons(6)
                .completedLessons(0)
                .xpReward(90)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch3)
                .unitNumber(12)
                .unitCode("u-12")
                .titleVi("Unit 12: Ngữ Điệu & Nối Âm Bản Xứ")
                .titleEn("Unit 12: Connected Speech & Intonation")
                .descriptionVi("Kỹ thuật nối âm linking sounds, nuốt âm elision và biến âm assimilation.")
                .isPremium(true)
                .status("locked")
                .iconType("speech")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(95)
                .build());

        // ==========================================
        // CHAPTER 4: Luyện Thi Chứng Chỉ (TOEIC & IELTS)
        // ==========================================
        CurriculumChapter ch4 = chapterRepository.save(CurriculumChapter.builder()
                .chapterNumber(4)
                .titleVi("Chương 4: Luyện Thi Chứng Chỉ & Chinh Phục B2/C1")
                .titleEn("Chapter 4: Exam Mastery & Advanced Fluency")
                .descriptionVi("Bộ đề tinh tuyển và chiến thuật bứt phá band điểm thi TOEIC 800+ và IELTS 7.0+.")
                .targetCefrLevel("C1")
                .isPremium(true)
                .totalXpReward(430)
                .status("LOCKED")
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch4)
                .unitNumber(13)
                .unitCode("u-13")
                .titleVi("Unit 13: Chiến Lược Nghe TOEIC Part 1-4")
                .titleEn("Unit 13: TOEIC Listening Tactics")
                .descriptionVi("Phương pháp bắt bẫy phát âm, từ đồng nghĩa và từ gây nhiễu trong đề thi TOEIC.")
                .isPremium(true)
                .status("locked")
                .iconType("grad")
                .totalLessons(6)
                .completedLessons(0)
                .xpReward(100)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch4)
                .unitNumber(14)
                .unitCode("u-14")
                .titleVi("Unit 14: Đọc Hiểu Nhanh TOEIC Part 7")
                .titleEn("Unit 14: TOEIC Reading Speed")
                .descriptionVi("Kỹ thuật Skimming và Scanning xử lý đoạn văn kép và đoạn văn ba.")
                .isPremium(true)
                .status("locked")
                .iconType("book")
                .totalLessons(6)
                .completedLessons(0)
                .xpReward(100)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch4)
                .unitNumber(15)
                .unitCode("u-15")
                .titleVi("Unit 15: Phản Xạ IELTS Speaking Part 1 & 2")
                .titleEn("Unit 15: IELTS Speaking Fluency")
                .descriptionVi("Khai triển ý tưởng theo mô hình P.E.E.L và kéo dài câu trả lời mượt mà.")
                .isPremium(true)
                .status("locked")
                .iconType("speech")
                .totalLessons(5)
                .completedLessons(0)
                .xpReward(110)
                .build());

        unitRepository.save(CurriculumUnit.builder()
                .chapter(ch4)
                .unitNumber(16)
                .unitCode("u-16")
                .titleVi("Unit 16: Viết Luận Học Thuật IELTS Writing")
                .titleEn("Unit 16: IELTS Academic Writing")
                .descriptionVi("Cách lập luận chặt chẽ, sử dụng từ nối học thuật và từ vựng band 7.5+.")
                .isPremium(true)
                .status("locked")
                .iconType("crown")
                .totalLessons(6)
                .completedLessons(0)
                .xpReward(120)
                .build());

        log.info("Successfully seeded curriculum chapters, units, and lessons into PostgreSQL database!");
    }
}
