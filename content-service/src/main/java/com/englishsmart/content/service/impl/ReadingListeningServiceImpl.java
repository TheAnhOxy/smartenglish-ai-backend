package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;
import com.englishsmart.content.entity.Lesson;
import com.englishsmart.content.enums.LessonType;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.LessonRepository;
import com.englishsmart.content.service.ReadingListeningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.englishsmart.content.repository.CourseRepository;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReadingListeningServiceImpl implements ReadingListeningService {

    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ReadingPassageResponseDTO> getReadingPassages(String cefrLevel, Long topicId) {
        List<Lesson> lessons = lessonRepository.findByLessonType(LessonType.READING);
        List<ReadingPassageResponseDTO> result = new ArrayList<>();

        for (Lesson lesson : lessons) {
            result.add(mapToReadingPassageDTO(lesson));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public ReadingPassageResponseDTO getReadingPassageDetail(Long id) {
        return lessonRepository.findById(id)
                .map(this::mapToReadingPassageDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài đọc với ID: " + id));
    }

    @Override
    @Transactional
    public ReadingPassageResponseDTO createReadingPassage(com.englishsmart.content.dto.request.ReadingPassageRequestDTO request) {
        log.info("Admin tạo bài đọc mới: {}", request.getTitleVi());
        Map<String, Object> blocks = new HashMap<>();
        blocks.put("passageText", request.getPassageText());
        blocks.put("keyVocabulary", request.getKeyVocabulary());
        blocks.put("questions", request.getQuestions());

        Lesson lesson = Lesson.builder()
                .titleVi(request.getTitleVi())
                .titleEn(request.getTitleEn())
                .lessonType(LessonType.READING)
                .contentBlocks(blocks)
                .estimatedMin(request.getEstimatedMin() != null ? request.getEstimatedMin() : 10)
                .xpReward(request.getXpReward() != null ? request.getXpReward() : 35)
                .isFreePreview(true)
                .position((short) 1)
                .build();

        // Assign to first course if available
        List<com.englishsmart.content.entity.Course> courses = courseRepository.findAll();
        if (!courses.isEmpty()) {
            lesson.setCourse(courses.get(0));
        }

        lesson = lessonRepository.save(lesson);
        return mapToReadingPassageDTO(lesson);
    }

    @Override
    @Transactional
    public ReadingPassageResponseDTO updateReadingPassage(Long id, com.englishsmart.content.dto.request.ReadingPassageRequestDTO request) {
        log.info("Admin cập nhật bài đọc ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài đọc với ID: " + id));

        if (request.getTitleVi() != null) lesson.setTitleVi(request.getTitleVi());
        if (request.getTitleEn() != null) lesson.setTitleEn(request.getTitleEn());
        if (request.getEstimatedMin() != null) lesson.setEstimatedMin(request.getEstimatedMin());
        if (request.getXpReward() != null) lesson.setXpReward(request.getXpReward());

        Map<String, Object> blocks = new HashMap<>();
        blocks.put("passageText", request.getPassageText());
        blocks.put("keyVocabulary", request.getKeyVocabulary());
        blocks.put("questions", request.getQuestions());
        lesson.setContentBlocks(blocks);

        lesson = lessonRepository.save(lesson);
        return mapToReadingPassageDTO(lesson);
    }

    @Override
    @Transactional
    public void deleteReadingPassage(Long id) {
        log.info("Admin xóa bài đọc ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài đọc với ID: " + id));
        lessonRepository.delete(lesson);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ListeningLessonResponseDTO> getListeningLessons(String cefrLevel, Long topicId) {
        List<Lesson> lessons = lessonRepository.findByLessonType(LessonType.LISTENING);
        List<ListeningLessonResponseDTO> result = new ArrayList<>();

        for (Lesson lesson : lessons) {
            result.add(mapToListeningLessonDTO(lesson));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public ListeningLessonResponseDTO getListeningLessonDetail(Long id) {
        return lessonRepository.findById(id)
                .map(this::mapToListeningLessonDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nghe với ID: " + id));
    }

    @Override
    @Transactional
    public ListeningLessonResponseDTO createListeningLesson(com.englishsmart.content.dto.request.ListeningLessonRequestDTO request) {
        log.info("Admin tạo bài nghe mới: {}", request.getTitleVi());
        Map<String, Object> blocks = new HashMap<>();
        blocks.put("audioUrl", request.getAudioUrl());
        blocks.put("durationSec", request.getDurationSec());
        blocks.put("defaultPlaybackSpeed", request.getDefaultPlaybackSpeed());
        blocks.put("syncedTranscripts", request.getSyncedTranscripts());
        blocks.put("questions", request.getQuestions());

        Lesson lesson = Lesson.builder()
                .titleVi(request.getTitleVi())
                .titleEn(request.getTitleEn())
                .lessonType(LessonType.LISTENING)
                .contentBlocks(blocks)
                .estimatedMin(request.getEstimatedMin() != null ? request.getEstimatedMin() : 12)
                .xpReward(request.getXpReward() != null ? request.getXpReward() : 40)
                .isFreePreview(true)
                .position((short) 1)
                .build();

        List<com.englishsmart.content.entity.Course> courses = courseRepository.findAll();
        if (!courses.isEmpty()) {
            lesson.setCourse(courses.get(0));
        }

        lesson = lessonRepository.save(lesson);
        return mapToListeningLessonDTO(lesson);
    }

    @Override
    @Transactional
    public ListeningLessonResponseDTO updateListeningLesson(Long id, com.englishsmart.content.dto.request.ListeningLessonRequestDTO request) {
        log.info("Admin cập nhật bài nghe ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nghe với ID: " + id));

        if (request.getTitleVi() != null) lesson.setTitleVi(request.getTitleVi());
        if (request.getTitleEn() != null) lesson.setTitleEn(request.getTitleEn());
        if (request.getEstimatedMin() != null) lesson.setEstimatedMin(request.getEstimatedMin());
        if (request.getXpReward() != null) lesson.setXpReward(request.getXpReward());

        Map<String, Object> blocks = new HashMap<>();
        blocks.put("audioUrl", request.getAudioUrl());
        blocks.put("durationSec", request.getDurationSec());
        blocks.put("defaultPlaybackSpeed", request.getDefaultPlaybackSpeed());
        blocks.put("syncedTranscripts", request.getSyncedTranscripts());
        blocks.put("questions", request.getQuestions());
        lesson.setContentBlocks(blocks);

        lesson = lessonRepository.save(lesson);
        return mapToListeningLessonDTO(lesson);
    }

    @Override
    @Transactional
    public void deleteListeningLesson(Long id) {
        log.info("Admin xóa bài nghe ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nghe với ID: " + id));
        lessonRepository.delete(lesson);
    }


    private ReadingPassageResponseDTO mapToReadingPassageDTO(Lesson lesson) {
        return ReadingPassageResponseDTO.builder()
                .id(lesson.getId())
                .titleEn(lesson.getTitleEn())
                .titleVi(lesson.getTitleVi())
                .cefrLevel("B1")
                .topicName("General English")
                .passageText("Artificial Intelligence is transforming how we communicate and learn languages globally.")
                .keyVocabulary(List.of(
                        Map.of("word", "Artificial Intelligence", "meaningVi", "Trí tuệ nhân tạo", "ipaUs", "/ˌɑːrtɪˈfɪʃl ɪnˈtelɪdʒəns/"),
                        Map.of("word", "Transform", "meaningVi", "Biến đổi, chuyển đổi", "ipaUs", "/trænsˈfɔːrm/")
                ))
                .questions(List.of(
                        Map.of("id", 1, "questionText", "What is AI doing to language learning?",
                                "options", List.of("A. Transforming it", "B. Stopping it", "C. Ignoring it"),
                                "correctAnswer", "A", "explanationVi", "Đoạn văn ghi rõ AI đang làm thay đổi việc học ngôn ngữ.")
                ))
                .estimatedMin(lesson.getEstimatedMin() != null ? lesson.getEstimatedMin() : 10)
                .xpReward(lesson.getXpReward() != null ? lesson.getXpReward() : 30)
                .build();
    }

    private ListeningLessonResponseDTO mapToListeningLessonDTO(Lesson lesson) {
        return ListeningLessonResponseDTO.builder()
                .id(lesson.getId())
                .titleEn(lesson.getTitleEn())
                .titleVi(lesson.getTitleVi())
                .cefrLevel("B1")
                .audioUrl("https://cdn.smartenglish.com/audio/listening_b1_sample.mp3")
                .durationSec(180)
                .defaultPlaybackSpeed(1.0)
                .syncedTranscripts(List.of(
                        Map.of("startMs", 0, "endMs", 4000, "text", "Hello, welcome to SmartEnglish Listening practice."),
                        Map.of("startMs", 4100, "endMs", 8500, "text", "Today we will talk about ordering food at a restaurant.")
                ))
                .questions(List.of(
                        Map.of("id", 1, "questionText", "What is the main topic of today's listening lesson?",
                                "options", List.of("A. Buying clothes", "B. Ordering food", "C. Booking a hotel"),
                                "correctAnswer", "B", "explanationVi", "Hội thoại nghe nói về việc đặt món ăn tại nhà hàng.")
                ))
                .estimatedMin(lesson.getEstimatedMin() != null ? lesson.getEstimatedMin() : 15)
                .xpReward(lesson.getXpReward() != null ? lesson.getXpReward() : 40)
                .build();
    }
}
