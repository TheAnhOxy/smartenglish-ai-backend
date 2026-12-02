package com.englishsmart.content.service.impl;

import com.englishsmart.content.client.AuthUserClient;
import com.englishsmart.content.dto.request.CourseRequestDTO;
import com.englishsmart.content.dto.response.CourseResponseDTO;
import com.englishsmart.content.dto.response.CourseTreeDTO;
import com.englishsmart.content.dto.response.LessonResponseDTO;
import com.englishsmart.content.entity.Course;
import com.englishsmart.content.entity.Lesson;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.CourseRepository;
import com.englishsmart.content.repository.LessonRepository;
import com.englishsmart.content.service.CourseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final ModelMapper modelMapper;
    private final AuthUserClient authUserClient;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "courses_curriculum")
    public List<CourseTreeDTO> getCurriculumTree() {
        log.info("Lấy danh mục cây lộ trình khóa học và bài học cho leo tháp Duolingo từ PostgreSQL");
        List<Course> courses = courseRepository.findByIsPublishedTrueOrderByIdAsc();
        if (courses.isEmpty()) {
            courses = courseRepository.findAllByOrderByIdAsc();
        }

        List<CourseTreeDTO> tree = new ArrayList<>();
        int chapterIndex = 1;

        for (Course course : courses) {
            List<Lesson> lessons = lessonRepository.findByCourseIdOrderByPositionAsc(course.getId());
            List<LessonResponseDTO> lessonDTOs = lessons.stream()
                    .map(l -> mapToLessonResponse(l, course))
                    .collect(Collectors.toList());

            String source = (course.getCreatedBy() != null && course.getCreatedBy() > 1L) ? "TEACHER" : "SYSTEM";
            tree.add(CourseTreeDTO.builder()
                    .id(course.getId())
                    .chapterNumber(chapterIndex++)
                    .titleVi(course.getTitleVi())
                    .titleEn(course.getTitleEn())
                    .descriptionVi(course.getDescriptionVi())
                    .thumbnailUrl(course.getThumbnailUrl())
                    .cefrLevelMin(course.getCefrLevelMin())
                    .cefrLevelMax(course.getCefrLevelMax())
                    .isPremium(Boolean.TRUE.equals(course.getIsPremium()))
                    .totalLessons(lessons.size())
                    .estimatedHours(course.getEstimatedHours())
                    .source(source)
                    .ownership(source)
                    .createdBy(course.getCreatedBy() != null ? course.getCreatedBy() : 1L)
                    .lessons(lessonDTOs)
                    .build());
        }

        return tree;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "courses_list")
    public List<CourseResponseDTO> getAllCourses() {
        return courseRepository.findAllByOrderByIdAsc().stream()
                .map(this::mapToCourseResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "courses_detail", key = "#id")
    public CourseResponseDTO getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + id));
        return mapToCourseResponse(course);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "courses_curriculum", allEntries = true),
            @CacheEvict(value = "courses_list", allEntries = true),
            @CacheEvict(value = "courses_detail", allEntries = true)
    })
    public CourseResponseDTO createCourse(CourseRequestDTO request) {
        log.info("Admin tạo khóa học mới: {}", request.getTitleVi());
        Course course = modelMapper.map(request, Course.class);
        course.setId(null);
        if (course.getTotalLessons() == null) course.setTotalLessons(0);
        if (course.getCreatedBy() == null) course.setCreatedBy(request.getCreatedBy() != null ? request.getCreatedBy() : 1L);
        if (course.getIsPublished() == null) course.setIsPublished(true);
        if (course.getIsPremium() == null) course.setIsPremium(Boolean.TRUE.equals(request.getIsPremium()));

        course = courseRepository.save(course);
        return mapToCourseResponse(course);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "courses_curriculum", allEntries = true),
            @CacheEvict(value = "courses_list", allEntries = true),
            @CacheEvict(value = "courses_detail", allEntries = true)
    })
    public CourseResponseDTO updateCourse(Long id, CourseRequestDTO request) {
        log.info("Admin cập nhật khóa học ID: {}", id);
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + id));

        modelMapper.map(request, course);

        course = courseRepository.save(course);
        return mapToCourseResponse(course);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "courses_curriculum", allEntries = true),
            @CacheEvict(value = "courses_list", allEntries = true),
            @CacheEvict(value = "courses_detail", allEntries = true)
    })
    public void deleteCourse(Long id) {
        log.info("Admin xóa khóa học ID: {}", id);
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + id));
        courseRepository.delete(course);
    }

    private CourseResponseDTO mapToCourseResponse(Course c) {
        CourseResponseDTO dto = modelMapper.map(c, CourseResponseDTO.class);
        if (dto.getCreatedBy() == null) {
            dto.setCreatedBy(c.getCreatedBy() != null ? c.getCreatedBy() : 1L);
        }
        String source = (dto.getCreatedBy() != null && dto.getCreatedBy() > 1L) ? "TEACHER" : "SYSTEM";
        dto.setSource(source);
        dto.setOwnership(source);
        if ("TEACHER".equals(source)) {
            AuthUserClient.UserInfo author = authUserClient.getUser(dto.getCreatedBy());
            if (author != null) {
                dto.setAuthorName(author.name());
                dto.setAuthorEmail(author.email());
            }
        }
        return dto;
    }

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
