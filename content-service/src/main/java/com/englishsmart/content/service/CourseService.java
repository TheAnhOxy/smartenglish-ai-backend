package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.CourseRequestDTO;
import com.englishsmart.content.dto.response.CourseResponseDTO;
import com.englishsmart.content.dto.response.CourseTreeDTO;

import java.util.List;

public interface CourseService {

    List<CourseTreeDTO> getCurriculumTree();

    List<CourseResponseDTO> getAllCourses();

    CourseResponseDTO getCourseById(Long id);

    CourseResponseDTO createCourse(CourseRequestDTO request);

    CourseResponseDTO updateCourse(Long id, CourseRequestDTO request);

    void deleteCourse(Long id);
}
