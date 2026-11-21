package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.LessonRequestDTO;
import com.englishsmart.content.dto.response.LessonResponseDTO;
import com.englishsmart.content.entity.Course;
import com.englishsmart.content.entity.Lesson;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.CourseRepository;
import com.englishsmart.content.repository.LessonRepository;
import com.englishsmart.content.service.LessonService;
import com.englishsmart.content.service.VideoStorageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class LessonServiceImpl implements LessonService {

    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;
    private final VideoStorageService videoStorageService;
    private final ModelMapper modelMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LessonServiceImpl(
            LessonRepository lessonRepository,
            CourseRepository courseRepository,
            ModelMapper modelMapper,
            @Autowired(required = false) VideoStorageService videoStorageService
    ) {
        this.lessonRepository = lessonRepository;
        this.courseRepository = courseRepository;
        this.modelMapper = modelMapper;
        this.videoStorageService = videoStorageService;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lessons_by_course", key = "#courseId")
    public List<LessonResponseDTO> getLessonsByCourseId(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + courseId));

        return lessonRepository.findByCourseIdOrderByPositionAsc(courseId).stream()
                .map(l -> mapToLessonResponse(l, course))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lessons_detail", key = "#id")
    public LessonResponseDTO getLessonById(Long id) {
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học với ID: " + id));
        return mapToLessonResponse(lesson, lesson.getCourse());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "lessons_by_course", allEntries = true),
            @CacheEvict(value = "lessons_detail", allEntries = true),
            @CacheEvict(value = "courses_curriculum", allEntries = true),
            @CacheEvict(value = "courses_detail", allEntries = true)
    })
    public LessonResponseDTO createLesson(LessonRequestDTO request) {
        log.info("Admin tạo bài học mới: {}", request.getTitleVi());
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + request.getCourseId()));

        Lesson prerequisite = null;
        if (request.getPrerequisiteLessonId() != null) {
            prerequisite = lessonRepository.findById(request.getPrerequisiteLessonId()).orElse(null);
        }

        // Ánh xạ các trường chung từ RequestDTO sang Entity bằng ModelMapper
        Lesson lesson = modelMapper.map(request, Lesson.class);
        lesson.setId(null); // Đảm bảo tạo mới
        lesson.setCourse(course);
        lesson.setPrerequisiteLesson(prerequisite);

        if (lesson.getPosition() == null) {
            lesson.setPosition((short) 1);
        }
        if (lesson.getXpReward() == null) {
            lesson.setXpReward(30);
        }
        if (lesson.getEstimatedMin() == null) {
            lesson.setEstimatedMin((short) 10);
        }
        if (lesson.getIsFreePreview() == null) {
            lesson.setIsFreePreview(true);
        }

        lesson = lessonRepository.save(lesson);

        // Cập nhật lại totalLessons trong Course
        List<Lesson> allInCourse = lessonRepository.findByCourseIdOrderByPositionAsc(course.getId());
        course.setTotalLessons(allInCourse.size());
        courseRepository.save(course);

        return mapToLessonResponse(lesson, course);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "lessons_by_course", allEntries = true),
            @CacheEvict(value = "lessons_detail", key = "#id"),
            @CacheEvict(value = "courses_curriculum", allEntries = true),
            @CacheEvict(value = "courses_detail", allEntries = true)
    })
    public LessonResponseDTO updateLesson(Long id, LessonRequestDTO request) {
        log.info("Admin cập nhật bài học ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học với ID: " + id));

        if (request.getCourseId() != null && (lesson.getCourse() == null || !request.getCourseId().equals(lesson.getCourse().getId()))) {
            Course course = courseRepository.findById(request.getCourseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + request.getCourseId()));
            lesson.setCourse(course);
        }

        // TỰ ĐỘNG DỌN RÁC VIDEO CŨ TRÊN CLOUDFLARE R2:
        // Nếu bài học có video cũ và video mới bị thay đổi hoặc gỡ bỏ -> Xóa video cũ trên Cloudflare R2
        if (request.getContentBlocks() != null) {
            String oldVideoUrl = extractVideoUrl(lesson.getContentBlocks());
            String newVideoUrl = extractVideoUrl(request.getContentBlocks());
            if (StringUtils.hasText(oldVideoUrl) && !oldVideoUrl.equals(newVideoUrl) && videoStorageService != null) {
                log.info("Phát hiện video bài học ID {} thay đổi: '{}' -> '{}'. Tiến hành dọn dẹp video cũ trên Cloudflare R2...",
                        id, oldVideoUrl, newVideoUrl);
                try {
                    videoStorageService.deleteVideo(oldVideoUrl);
                } catch (Exception e) {
                    log.warn("Không thể xóa video cũ: {}", e.getMessage());
                }
            }
        }

        if (request.getPrerequisiteLessonId() != null) {
            Lesson prerequisite = lessonRepository.findById(request.getPrerequisiteLessonId()).orElse(null);
            lesson.setPrerequisiteLesson(prerequisite);
        }

        // Ánh xạ cập nhật các trường không null từ RequestDTO sang Entity bằng ModelMapper
        modelMapper.map(request, lesson);

        lesson = lessonRepository.save(lesson);
        return mapToLessonResponse(lesson, lesson.getCourse());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "lessons_by_course", allEntries = true),
            @CacheEvict(value = "lessons_detail", key = "#id"),
            @CacheEvict(value = "courses_curriculum", allEntries = true),
            @CacheEvict(value = "courses_detail", allEntries = true)
    })
    public void deleteLesson(Long id) {
        log.info("Admin xóa bài học ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học với ID: " + id));

        // TỰ ĐỘNG XÓA VIDEO TRÊN CLOUDFLARE R2 KHI BÀI HỌC BỊ XÓA
        String oldVideoUrl = extractVideoUrl(lesson.getContentBlocks());
        if (StringUtils.hasText(oldVideoUrl) && videoStorageService != null) {
            log.info("Bài học ID {} bị xóa. Dọn dẹp video tương ứng trên Cloudflare R2: {}", id, oldVideoUrl);
            try {
                videoStorageService.deleteVideo(oldVideoUrl);
            } catch (Exception e) {
                log.warn("Không thể xóa video khi xóa bài học: {}", e.getMessage());
            }
        }

        Course course = lesson.getCourse();
        lessonRepository.delete(lesson);

        if (course != null) {
            List<Lesson> allInCourse = lessonRepository.findByCourseIdOrderByPositionAsc(course.getId());
            course.setTotalLessons(allInCourse.size());
            courseRepository.save(course);
        }
    }

    /**
     * Trích xuất đường dẫn videoUrl từ trường contentBlocks (hỗ trợ cả JSON String và JsonNode/Object)
     */
    private String extractVideoUrl(Object contentBlocks) {
        if (contentBlocks == null) return null;
        try {
            JsonNode root;
            if (contentBlocks instanceof String str) {
                if (!StringUtils.hasText(str) || !str.trim().startsWith("[")) {
                    return null;
                }
                root = objectMapper.readTree(str);
            } else {
                root = objectMapper.valueToTree(contentBlocks);
            }

            if (root != null && root.isArray()) {
                for (JsonNode block : root) {
                    String type = block.path("type").asText("");
                    if ("video".equalsIgnoreCase(type)) {
                        String url = block.path("videoUrl").asText(null);
                        if (StringUtils.hasText(url)) {
                            return url.trim();
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Không thể parse videoUrl từ contentBlocks: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Ánh xạ từ Entity Lesson sang LessonResponseDTO sử dụng ModelMapper và bổ sung các trường liên kết
     */
    private LessonResponseDTO mapToLessonResponse(Lesson l, Course course) {
        LessonResponseDTO dto = modelMapper.map(l, LessonResponseDTO.class);
        if (course != null) {
            dto.setCourseId(course.getId());
            dto.setCourseTitleVi(course.getTitleVi());
            dto.setCourseTitleEn(course.getTitleEn());
            dto.setCoursePremium(Boolean.TRUE.equals(course.getIsPremium()));
        }
        if (l.getPrerequisiteLesson() != null) {
            dto.setPrerequisiteLessonId(l.getPrerequisiteLesson().getId());
        }
        if (dto.getXpReward() == null) {
            dto.setXpReward(30);
        }
        if (dto.getEstimatedMin() == null) {
            dto.setEstimatedMin((short) 10);
        }
        return dto;
    }
}
