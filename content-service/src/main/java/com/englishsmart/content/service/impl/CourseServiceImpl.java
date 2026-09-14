package com.englishsmart.content.service.impl;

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

    @Override
    @Transactional(readOnly = true)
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

            tree.add(CourseTreeDTO.builder()
                    .id(course.getId())
                    .chapterNumber(chapterIndex++)
                    .titleVi(course.getTitleVi())
                    .titleEn(course.getTitleEn())
                    .descriptionVi(course.getDescriptionVi())
                    .cefrLevelMin(course.getCefrLevelMin())
                    .cefrLevelMax(course.getCefrLevelMax())
                    .isPremium(Boolean.TRUE.equals(course.getIsPremium()))
                    .totalLessons(lessons.size())
                    .estimatedHours(course.getEstimatedHours())
                    .lessons(lessonDTOs)
                    .build());
        }

        return tree;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseResponseDTO> getAllCourses() {
        return courseRepository.findAllByOrderByIdAsc().stream()
                .map(this::mapToCourseResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponseDTO getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + id));
        return mapToCourseResponse(course);
    }

    @Override
    @Transactional
    public CourseResponseDTO createCourse(CourseRequestDTO request) {
        log.info("Admin tạo khóa học mới: {}", request.getTitleVi());
        Course course = Course.builder()
                .titleVi(request.getTitleVi())
                .titleEn(request.getTitleEn())
                .descriptionVi(request.getDescriptionVi())
                .courseType(request.getCourseType())
                .cefrLevelMin(request.getCefrLevelMin())
                .cefrLevelMax(request.getCefrLevelMax())
                .targetExam(request.getTargetExam())
                .thumbnailUrl(request.getThumbnailUrl())
                .totalLessons(request.getTotalLessons() != null ? request.getTotalLessons() : 0)
                .estimatedHours(request.getEstimatedHours())
                .isPremium(Boolean.TRUE.equals(request.getIsPremium()))
                .isPublished(request.getIsPublished() != null ? request.getIsPublished() : true)
                .build();

        course = courseRepository.save(course);
        return mapToCourseResponse(course);
    }

    @Override
    @Transactional
    public CourseResponseDTO updateCourse(Long id, CourseRequestDTO request) {
        log.info("Admin cập nhật khóa học ID: {}", id);
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + id));

        if (request.getTitleVi() != null) course.setTitleVi(request.getTitleVi());
        if (request.getTitleEn() != null) course.setTitleEn(request.getTitleEn());
        if (request.getDescriptionVi() != null) course.setDescriptionVi(request.getDescriptionVi());
        if (request.getCourseType() != null) course.setCourseType(request.getCourseType());
        if (request.getCefrLevelMin() != null) course.setCefrLevelMin(request.getCefrLevelMin());
        if (request.getCefrLevelMax() != null) course.setCefrLevelMax(request.getCefrLevelMax());
        if (request.getTargetExam() != null) course.setTargetExam(request.getTargetExam());
        if (request.getThumbnailUrl() != null) course.setThumbnailUrl(request.getThumbnailUrl());
        if (request.getTotalLessons() != null) course.setTotalLessons(request.getTotalLessons());
        if (request.getEstimatedHours() != null) course.setEstimatedHours(request.getEstimatedHours());
        if (request.getIsPremium() != null) course.setIsPremium(request.getIsPremium());
        if (request.getIsPublished() != null) course.setIsPublished(request.getIsPublished());

        course = courseRepository.save(course);
        return mapToCourseResponse(course);
    }

    @Override
    @Transactional
    public void deleteCourse(Long id) {
        log.info("Admin xóa khóa học ID: {}", id);
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + id));
        courseRepository.delete(course);
    }

    private CourseResponseDTO mapToCourseResponse(Course c) {
        return CourseResponseDTO.builder()
                .id(c.getId())
                .titleVi(c.getTitleVi())
                .titleEn(c.getTitleEn())
                .descriptionVi(c.getDescriptionVi())
                .courseType(c.getCourseType())
                .cefrLevelMin(c.getCefrLevelMin())
                .cefrLevelMax(c.getCefrLevelMax())
                .targetExam(c.getTargetExam())
                .thumbnailUrl(c.getThumbnailUrl())
                .totalLessons(c.getTotalLessons())
                .estimatedHours(c.getEstimatedHours())
                .isPremium(c.getIsPremium())
                .isPublished(c.getIsPublished())
                .build();
    }

    private LessonResponseDTO mapToLessonResponse(Lesson l, Course course) {
        return LessonResponseDTO.builder()
                .id(l.getId())
                .courseId(course.getId())
                .courseTitleVi(course.getTitleVi())
                .courseTitleEn(course.getTitleEn())
                .titleVi(l.getTitleVi())
                .titleEn(l.getTitleEn())
                .lessonType(l.getLessonType())
                .position(l.getPosition())
                .contentBlocks(l.getContentBlocks())
                .vocabWordIds(l.getVocabWordIds())
                .xpReward(l.getXpReward() != null ? l.getXpReward() : 30)
                .prerequisiteLessonId(l.getPrerequisiteLesson() != null ? l.getPrerequisiteLesson().getId() : null)
                .estimatedMin(l.getEstimatedMin() != null ? l.getEstimatedMin() : 10)
                .isFreePreview(l.getIsFreePreview())
                .build();
    }
}
