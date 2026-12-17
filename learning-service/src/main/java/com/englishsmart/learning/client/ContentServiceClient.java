package com.englishsmart.learning.client;

import com.englishsmart.learning.client.dto.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "content-service", url = "${CONTENT_SERVICE_URL:${app.services.content-service.url:http://localhost:8082}}")
public interface ContentServiceClient {

    @GetMapping("/content/courses/tree")
    ClientApiResponse<List<CourseTreeClientDTO>> getCourseCurriculumTree();

    @GetMapping("/content/lessons/{id}/internal")
    ClientApiResponse<LessonClientDTO> getLessonById(@PathVariable("id") Long id);

    @GetMapping("/content/topics")
    ClientApiResponse<List<TopicClientDTO>> getTopics();

    @GetMapping("/content/words/explore")
    ClientApiResponse<PageClientDTO<WordExploreClientDTO>> exploreWords(
            @RequestParam("topicId") Long topicId,
            @RequestParam(value = "size", defaultValue = "100") int size
    );

    /** Từ vựng của một chủ đề theo trang (trang bắt đầu từ 1). */
    @GetMapping("/content/words/explore")
    ClientApiResponse<PageClientDTO<WordExploreClientDTO>> exploreWordsPage(
            @RequestParam("topicId") Long topicId,
            @RequestParam("page") int page,
            @RequestParam("size") int size
    );

    /** Danh sách đề đã xuất bản (phân trang từ 1), dùng để giao bài cụ thể trong nhiệm vụ ngày. */
    @GetMapping("/content/exams")
    ClientApiResponse<PageClientDTO<java.util.Map<String, Object>>> listPublishedExams(
            @RequestParam("category") String category,
            @RequestParam(value = "cefrLevel", required = false) String cefrLevel,
            @RequestParam("page") int page,
            @RequestParam("size") int size
    );

    @GetMapping("/content/exams/{id}")
    ClientApiResponse<java.util.Map<String, Object>> getExamById(@PathVariable("id") Long id);

    @GetMapping("/content/exams/placement/internal")
    ClientApiResponse<java.util.Map<String, Object>> getPlacementExamInternal();

    @GetMapping("/content/exams/{id}/internal")
    ClientApiResponse<java.util.Map<String, Object>> getExamInternalById(@PathVariable("id") Long id);
}
