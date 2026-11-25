package com.englishsmart.content.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContentGovernanceTest {

    @Mock private ContentChangeRequestRepository repository;

    private static ContentGovernanceRules.Change classify(String method, String path) {
        return ContentGovernanceRules.classify(method, path).orElse(null);
    }

    @Test
    @DisplayName("Thêm / sửa / xoá / xuất bản học liệu của giáo viên đều phải chờ duyệt")
    void classifiesContentChanges() {
        assertThat(classify("POST", "/admin/grammar-lessons")).isEqualTo(new ContentGovernanceRules.Change("GRAMMAR_LESSON", null, "CREATE"));
        assertThat(classify("PUT", "/api/v1/admin/reading-passages/14")).isEqualTo(new ContentGovernanceRules.Change("READING_PASSAGE", "14", "UPDATE"));
        assertThat(classify("DELETE", "/admin/courses/3")).isEqualTo(new ContentGovernanceRules.Change("COURSE", "3", "DELETE"));
        assertThat(classify("PATCH", "/admin/listening-lessons/5/publish")).isEqualTo(new ContentGovernanceRules.Change("LISTENING_LESSON", "5", "PUBLISH"));
        assertThat(classify("POST", "/admin/exams/7/duplicate")).isEqualTo(new ContentGovernanceRules.Change("EXAM", "7", "CREATE"));
        assertThat(classify("POST", "/admin/words/import")).isEqualTo(new ContentGovernanceRules.Change("WORD", null, "IMPORT"));
        assertThat(classify("POST", "/admin/words/auto-import")).isEqualTo(new ContentGovernanceRules.Change("WORD", null, "CREATE"));
        assertThat(ContentChangeService.queryParam("word=serendipity&x=1", "word")).isEqualTo("serendipity");
        assertThat(ContentChangeService.queryParam("x=1", "word")).isNull();
    }

    @Test
    @DisplayName("Đọc dữ liệu, xem trước, sinh nội dung AI và tải tệp không phải chờ duyệt")
    void readOnlyRequestsPassThrough() {
        assertThat(classify("GET", "/admin/grammar-lessons/1")).isNull();
        assertThat(classify("POST", "/admin/exams/validate")).isNull();
        assertThat(classify("POST", "/admin/lessons/generate-ai")).isNull();
        assertThat(classify("POST", "/admin/upload")).isNull();
        assertThat(classify("POST", "/admin/ai/contents")).isNull();
        assertThat(classify("POST", "/admin/content-reviews/1/approve")).isNull();
        assertThat(classify("DELETE", "/admin/ai/contents/abc")).isEqualTo(new ContentGovernanceRules.Change("AI_CONTENT", "abc", "DELETE"));
    }

    @Test
    @DisplayName("Giáo viên không được duyệt / từ chối nội dung AI")
    void aiReviewIsAdminOnly() {
        assertThat(ContentGovernanceRules.isReviewOnlyForAdmin("PUT", "/admin/ai/contents/abc/approve")).isTrue();
        assertThat(ContentGovernanceRules.isReviewOnlyForAdmin("PUT", "/api/admin/ai/contents/abc/reject")).isTrue();
        assertThat(ContentGovernanceRules.isReviewOnlyForAdmin("POST", "/admin/ai/contents/bulk-approve")).isTrue();
        assertThat(ContentGovernanceRules.isReviewOnlyForAdmin("GET", "/admin/ai/contents/abc")).isFalse();
        assertThat(ContentGovernanceRules.isTeacher("ROLE_TEACHER")).isTrue();
        assertThat(ContentGovernanceRules.isAdmin("teacher")).isFalse();
    }

    @Test
    @DisplayName("Sửa lại khi còn chờ duyệt: gộp vào yêu cầu cũ, tăng số lần sửa")
    void repeatedEditMergesIntoPendingRequest() {
        ContentChangeService service = new ContentChangeService(repository, new ObjectMapper(), null);
        ContentChangeRequest existing = ContentChangeRequest.builder().id(9L).resourceType("GRAMMAR_LESSON").resourceId("4")
                .action("UPDATE").httpMethod("PUT").requestPath("/admin/grammar-lessons/4").requestedBy(5L)
                .status(ContentChangeRequest.PENDING).revision(1).title("Cũ")
                .createdAt(OffsetDateTime.now()).updatedAt(OffsetDateTime.now()).build();
        when(repository.findByResourceTypeAndResourceIdAndStatus("GRAMMAR_LESSON", "4", "PENDING")).thenReturn(List.of(existing));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ContentChangeRequest saved = service.submit(new ContentGovernanceRules.Change("GRAMMAR_LESSON", "4", "UPDATE"),
                "PUT", "/admin/grammar-lessons/4", null, "application/json",
                "{\"title\":\"Thì hiện tại đơn\"}".getBytes(StandardCharsets.UTF_8), 5L, null);

        assertThat(saved.getId()).isEqualTo(9L);
        assertThat(saved.getRevision()).isEqualTo(2);
        assertThat(saved.getTitle()).isEqualTo("Thì hiện tại đơn");
        verify(repository, times(1)).save(any());
    }

    @Test
    @DisplayName("Xoá khi đang chờ sửa: yêu cầu sửa bị thay bằng yêu cầu xoá")
    void deleteSupersedesPendingEdit() {
        ContentChangeService service = new ContentChangeService(repository, new ObjectMapper(), null);
        ContentChangeRequest edit = ContentChangeRequest.builder().id(9L).resourceType("COURSE").resourceId("3")
                .action("UPDATE").httpMethod("PUT").requestPath("/admin/courses/3").requestedBy(5L)
                .status(ContentChangeRequest.PENDING).revision(1).title("Khoá A")
                .createdAt(OffsetDateTime.now()).updatedAt(OffsetDateTime.now()).build();
        when(repository.findByResourceTypeAndResourceIdAndStatus("COURSE", "3", "PENDING")).thenReturn(List.of(edit));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ContentChangeRequest saved = service.submit(new ContentGovernanceRules.Change("COURSE", "3", "DELETE"),
                "DELETE", "/admin/courses/3", null, null, new byte[0], 5L, null);

        assertThat(edit.getStatus()).isEqualTo(ContentChangeRequest.SUPERSEDED);
        assertThat(saved.getAction()).isEqualTo("DELETE");
        assertThat(saved.getStatus()).isEqualTo(ContentChangeRequest.PENDING);
        assertThat(saved.getTitle()).isEqualTo("Khoá A");
    }
}
