package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.LessonRequestDTO;
import com.englishsmart.content.dto.response.LessonResponseDTO;
import com.englishsmart.content.entity.Course;
import com.englishsmart.content.entity.Lesson;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.CourseRepository;
import com.englishsmart.content.repository.LessonRepository;
import com.englishsmart.content.service.LessonService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LessonServiceImpl implements LessonService {

    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;

    @Override
    @Transactional(readOnly = true)
    public List<LessonResponseDTO> getLessonsByCourseId(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + courseId));

        return lessonRepository.findByCourseIdOrderByPositionAsc(courseId).stream()
                .map(l -> mapToLessonResponse(l, course))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public LessonResponseDTO getLessonById(Long id) {
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học với ID: " + id));
        return mapToLessonResponse(lesson, lesson.getCourse());
    }

    @Override
    @Transactional
    public LessonResponseDTO createLesson(LessonRequestDTO request) {
        log.info("Admin tạo bài học mới: {}", request.getTitleVi());
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + request.getCourseId()));

        Lesson prerequisite = null;
        if (request.getPrerequisiteLessonId() != null) {
            prerequisite = lessonRepository.findById(request.getPrerequisiteLessonId()).orElse(null);
        }

        Lesson lesson = Lesson.builder()
                .course(course)
                .titleVi(request.getTitleVi())
                .titleEn(request.getTitleEn())
                .lessonType(request.getLessonType())
                .position(request.getPosition() != null ? request.getPosition() : 1)
                .contentBlocks(request.getContentBlocks())
                .vocabWordIds(request.getVocabWordIds())
                .xpReward(request.getXpReward() != null ? request.getXpReward() : 30)
                .prerequisiteLesson(prerequisite)
                .estimatedMin(request.getEstimatedMin() != null ? request.getEstimatedMin() : 10)
                .isFreePreview(request.getIsFreePreview() != null ? request.getIsFreePreview() : true)
                .build();

        lesson = lessonRepository.save(lesson);

        // Update totalLessons in Course
        List<Lesson> allInCourse = lessonRepository.findByCourseIdOrderByPositionAsc(course.getId());
        course.setTotalLessons(allInCourse.size());
        courseRepository.save(course);

        return mapToLessonResponse(lesson, course);
    }

    @Override
    @Transactional
    public LessonResponseDTO updateLesson(Long id, LessonRequestDTO request) {
        log.info("Admin cập nhật bài học ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học với ID: " + id));

        if (request.getCourseId() != null && !request.getCourseId().equals(lesson.getCourse().getId())) {
            Course course = courseRepository.findById(request.getCourseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học với ID: " + request.getCourseId()));
            lesson.setCourse(course);
        }

        if (request.getTitleVi() != null) lesson.setTitleVi(request.getTitleVi());
        if (request.getTitleEn() != null) lesson.setTitleEn(request.getTitleEn());
        if (request.getLessonType() != null) lesson.setLessonType(request.getLessonType());
        if (request.getPosition() != null) lesson.setPosition(request.getPosition());
        if (request.getContentBlocks() != null) lesson.setContentBlocks(request.getContentBlocks());
        if (request.getVocabWordIds() != null) lesson.setVocabWordIds(request.getVocabWordIds());
        if (request.getXpReward() != null) lesson.setXpReward(request.getXpReward());
        if (request.getEstimatedMin() != null) lesson.setEstimatedMin(request.getEstimatedMin());
        if (request.getIsFreePreview() != null) lesson.setIsFreePreview(request.getIsFreePreview());

        if (request.getPrerequisiteLessonId() != null) {
            Lesson prerequisite = lessonRepository.findById(request.getPrerequisiteLessonId()).orElse(null);
            lesson.setPrerequisiteLesson(prerequisite);
        }

        lesson = lessonRepository.save(lesson);
        return mapToLessonResponse(lesson, lesson.getCourse());
    }

    @Override
    @Transactional
    public void deleteLesson(Long id) {
        log.info("Admin xóa bài học ID: {}", id);
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học với ID: " + id));
        Course course = lesson.getCourse();
        lessonRepository.delete(lesson);

        if (course != null) {
            List<Lesson> allInCourse = lessonRepository.findByCourseIdOrderByPositionAsc(course.getId());
            course.setTotalLessons(allInCourse.size());
            courseRepository.save(course);
        }
    }

    private LessonResponseDTO mapToLessonResponse(Lesson l, Course course) {
        return LessonResponseDTO.builder()
                .id(l.getId())
                .courseId(course != null ? course.getId() : null)
                .courseTitleVi(course != null ? course.getTitleVi() : null)
                .courseTitleEn(course != null ? course.getTitleEn() : null)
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
