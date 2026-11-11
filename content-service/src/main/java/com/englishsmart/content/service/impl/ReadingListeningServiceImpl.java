package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.ListeningLessonRequestDTO;
import com.englishsmart.content.dto.request.ReadingPassageRequestDTO;
import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;
import com.englishsmart.content.entity.Lesson;
import com.englishsmart.content.entity.ListeningLesson;
import com.englishsmart.content.entity.ReadingPassage;
import com.englishsmart.content.enums.LessonType;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.CourseRepository;
import com.englishsmart.content.repository.LessonRepository;
import com.englishsmart.content.repository.ListeningLessonRepository;
import com.englishsmart.content.repository.ReadingPassageRepository;
import com.englishsmart.content.service.ReadingListeningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReadingListeningServiceImpl implements ReadingListeningService {

    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;
    private final ListeningLessonRepository listeningLessonRepository;
    private final ReadingPassageRepository readingPassageRepository;
    private final ModelMapper modelMapper;

    private static final String PUBLISHED = "published";

    /*
     * Học viên đọc từ kho bài đọc mà admin/giáo viên quản lý (content.reading_passages).
     * Trước đây đọc từ content.lessons (loại READING) nên bài đọc tạo trong admin không bao giờ tới học viên,
     * và bài tập giao kèm id bài đọc mở nhầm sang bài giảng trùng id. Không cache vì admin service không evict.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ReadingPassageResponseDTO> getReadingPassages(String cefrLevel, Long topicId) {
        String cefr = (cefrLevel != null && !cefrLevel.isBlank()) ? cefrLevel.trim().toUpperCase() : null;
        return readingPassageRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(this::isVisibleToLearners)
                .filter(p -> cefr == null || cefr.equalsIgnoreCase(p.getCefrLevel()))
                .map(p -> modelMapper.map(p, ReadingPassageResponseDTO.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReadingPassageResponseDTO getReadingPassageDetail(Long id) {
        return readingPassageRepository.findById(id)
                .filter(this::isVisibleToLearners)
                .map(p -> modelMapper.map(p, ReadingPassageResponseDTO.class))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài đọc với ID: " + id));
    }

    private boolean isVisibleToLearners(ReadingPassage passage) {
        return passage.getDeletedAt() == null && PUBLISHED.equalsIgnoreCase(passage.getStatus());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "reading_list", allEntries = true),
            @CacheEvict(value = "reading_detail", allEntries = true)
    })
    public ReadingPassageResponseDTO createReadingPassage(ReadingPassageRequestDTO request) {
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
                .xpReward(request.getXpReward() != null ? request.getXpReward() : 30)
                .isFreePreview(true)
                .position((short) 1)
                .build();

        List<com.englishsmart.content.entity.Course> courses = courseRepository.findAll();
        if (!courses.isEmpty()) {
            lesson.setCourse(courses.get(0));
        }

        lesson = lessonRepository.save(lesson);
        return mapToReadingPassageDTO(lesson);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "reading_list", allEntries = true),
            @CacheEvict(value = "reading_detail", allEntries = true)
    })
    public ReadingPassageResponseDTO updateReadingPassage(Long id, ReadingPassageRequestDTO request) {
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
    @Caching(evict = {
            @CacheEvict(value = "reading_list", allEntries = true),
            @CacheEvict(value = "reading_detail", allEntries = true)
    })
    public void deleteReadingPassage(Long id) {
        log.info("Admin xóa bài đọc ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài đọc với ID: " + id));
        lessonRepository.delete(lesson);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "reading_listening_list", key = "{#cefrLevel, #topicId}")
    public List<ListeningLessonResponseDTO> getListeningLessons(String cefrLevel, Long topicId) {
        List<ListeningLesson> lessons = listeningLessonRepository.findPublishedLessons(cefrLevel, null);
        return lessons.stream()
                .map(this::mapToListeningLessonDTO)
                .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "reading_listening_detail", key = "#id")
    public ListeningLessonResponseDTO getListeningLessonDetail(Long id) {
        return listeningLessonRepository.findById(id)
                .map(this::mapToListeningLessonDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nghe với ID: " + id));
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "reading_listening_list", allEntries = true),
            @CacheEvict(value = "reading_listening_detail", allEntries = true),
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true)
    })
    public ListeningLessonResponseDTO createListeningLesson(ListeningLessonRequestDTO request) {
        ListeningLesson entity = modelMapper.map(request, ListeningLesson.class);
        entity.setId(null);
        if (entity.getCefrLevel() == null) entity.setCefrLevel("B1");
        if (entity.getTopic() == null) entity.setTopic("Kinh doanh");
        if (entity.getCategory() == null) entity.setCategory("CONVERSATION");
        if (entity.getAccent() == null) entity.setAccent("US Accent");
        if (entity.getDurationSec() == null) entity.setDurationSec(60);
        if (entity.getDuration() == null) entity.setDuration("01:00");
        if (entity.getSyncedTranscripts() == null) entity.setSyncedTranscripts(request.getSyncedTranscripts() != null ? request.getSyncedTranscripts() : new ArrayList<>());
        if (entity.getQuestions() == null) entity.setQuestions(request.getQuestions() != null ? request.getQuestions() : new ArrayList<>());
        if (entity.getStatus() == null || entity.getStatus().isBlank()) entity.setStatus("published");
        if (entity.getAuthorName() == null || entity.getAuthorName().isBlank()) entity.setAuthorName("Admin");
        entity.setIsDeleted(false);

        ListeningLesson saved = listeningLessonRepository.save(entity);
        return mapToListeningLessonDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "reading_listening_list", allEntries = true),
            @CacheEvict(value = "reading_listening_detail", allEntries = true),
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true)
    })
    public ListeningLessonResponseDTO updateListeningLesson(Long id, ListeningLessonRequestDTO request) {
        ListeningLesson entity = listeningLessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nghe với ID: " + id));

        modelMapper.map(request, entity);
        if (request.getSyncedTranscripts() != null) entity.setSyncedTranscripts(request.getSyncedTranscripts());
        if (request.getVoiceConfig() != null) entity.setVoiceConfig(request.getVoiceConfig());
        if (request.getQuestions() != null) entity.setQuestions(request.getQuestions());

        ListeningLesson saved = listeningLessonRepository.save(entity);
        return mapToListeningLessonDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "reading_listening_list", allEntries = true),
            @CacheEvict(value = "reading_listening_detail", allEntries = true),
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true)
    })
    public void deleteListeningLesson(Long id) {
        ListeningLesson entity = listeningLessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nghe với ID: " + id));
        entity.setIsDeleted(true);
        listeningLessonRepository.save(entity);
    }

    private ReadingPassageResponseDTO mapToReadingPassageDTO(Lesson lesson) {
        ReadingPassageResponseDTO dto = modelMapper.map(lesson, ReadingPassageResponseDTO.class);
        dto.setCefrLevel("B1");
        dto.setTopic("General English");
        dto.setPassageText("Artificial Intelligence is transforming how we communicate and learn languages globally.");
        dto.setKeyVocabulary(List.of(
                Map.of("word", "Artificial Intelligence", "meaningVi", "Trí tuệ nhân tạo", "ipaUs", "/ˌɑːrtɪˈfɪʃl ɪnˈtelɪdʒəns/"),
                Map.of("word", "Transform", "meaningVi", "Biến đổi, chuyển đổi", "ipaUs", "/trænsˈfɔːrm/")
        ));
        dto.setQuestions(List.of(
                Map.of("id", 1, "questionText", "What is AI doing to language learning?",
                        "options", List.of("A. Transforming it", "B. Stopping it", "C. Ignoring it"),
                        "correctAnswer", "A", "explanationVi", "Đoạn văn ghi rõ AI đang làm thay đổi việc học ngôn ngữ.")
        ));
        if (dto.getEstimatedMin() == null) dto.setEstimatedMin((short) 10);
        if (dto.getXpReward() == null) dto.setXpReward(30);
        return dto;
    }

    private ListeningLessonResponseDTO mapToListeningLessonDTO(ListeningLesson entity) {
        if (entity == null) return null;
        ListeningLessonResponseDTO dto = modelMapper.map(entity, ListeningLessonResponseDTO.class);
        if (dto.getTitleVi() == null) dto.setTitleVi(entity.getTitle());
        if (dto.getTitleEn() == null) dto.setTitleEn(entity.getTitle());
        if (dto.getEstimatedMin() == null) {
            int estMin = entity.getDurationSec() != null ? Math.max(1, entity.getDurationSec() / 60) : 5;
            dto.setEstimatedMin((short) estMin);
        }
        if (dto.getXpReward() == null) dto.setXpReward(30);
        if (dto.getWaveform() == null || dto.getWaveform().isEmpty()) {
            dto.setWaveform(List.of(8, 16, 12, 22, 15, 9, 20, 14, 25, 11, 18, 13, 7, 19, 10));
        }
        return dto;
    }
}
