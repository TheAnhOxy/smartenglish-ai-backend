package com.englishsmart.content.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Giáo viên sửa yêu cầu bị từ chối và gửi lại: dùng lại chính yêu cầu đó, không tạo dòng mới. */
class ContentResubmitTest {

    private final ContentChangeRequestRepository repository = mock(ContentChangeRequestRepository.class);
    private final ContentChangeService service =
            new ContentChangeService(repository, new ObjectMapper(), mock(ContentOwnershipService.class));

    private ContentChangeRequest rejected(Long id, Long teacherId, String action, String path, String resourceId) {
        return ContentChangeRequest.builder()
                .id(id).resourceType("GRAMMAR_LESSON").resourceId(resourceId).action(action)
                .httpMethod(resourceId == null ? "POST" : "PUT").requestPath(path)
                .requestedBy(teacherId).status(ContentChangeRequest.REJECTED)
                .reviewNote("Thiếu ví dụ").revision(1).build();
    }

    @Test
    void reviseRejectedRequestReopensSameRow() {
        ContentChangeRequest req = rejected(12L, 7L, "CREATE", "/api/admin/grammar-lessons", null);
        when(repository.findById(12L)).thenReturn(Optional.of(req));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ContentChangeRequest saved = service.revise(12L, 7L, "application/json",
                "{\"title\":\"Present Perfect\"}".getBytes(StandardCharsets.UTF_8));

        assertThat(saved.getId()).isEqualTo(12L);
        assertThat(saved.getStatus()).isEqualTo(ContentChangeRequest.PENDING);
        assertThat(saved.getRevision()).isEqualTo(2);
        assertThat(saved.getReviewNote()).isEqualTo("Thiếu ví dụ");
        assertThat(saved.getTitle()).isEqualTo("Present Perfect");
        assertThat(service.toView(saved, false)).containsEntry("resubmitted", true);
    }

    @Test
    void onlyOwnerCanResubmit() {
        when(repository.findById(12L)).thenReturn(Optional.of(rejected(12L, 7L, "CREATE", "/api/admin/grammar-lessons", null)));
        assertThatThrownBy(() -> service.revise(12L, 8L, "application/json", "{}".getBytes(StandardCharsets.UTF_8)))
                .hasMessageContaining("Chỉ người gửi");
    }

    @Test
    void editingAgainAfterRejectedUpdateReusesThatRequest() {
        ContentChangeRequest req = rejected(30L, 7L, "UPDATE", "/api/admin/grammar-lessons/5", "5");
        when(repository.findByResourceTypeAndResourceIdAndStatus("GRAMMAR_LESSON", "5", ContentChangeRequest.PENDING))
                .thenReturn(List.of());
        when(repository.findByResourceTypeAndResourceIdAndStatus("GRAMMAR_LESSON", "5", ContentChangeRequest.REJECTED))
                .thenReturn(List.of(req));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ContentChangeRequest saved = service.submit(new ContentGovernanceRules.Change("GRAMMAR_LESSON", "5", "UPDATE"),
                "PUT", "/api/admin/grammar-lessons/5", null, "application/json",
                "{\"title\":\"Sửa lại\"}".getBytes(StandardCharsets.UTF_8), 7L, "gv@example.com");

        assertThat(saved.getId()).isEqualTo(30L);
        assertThat(saved.getStatus()).isEqualTo(ContentChangeRequest.PENDING);
        assertThat(saved.getRevision()).isEqualTo(2);
        verify(repository, never()).findByRequestedByAndStatusAndRequestPathAndResourceIdIsNull(eq(7L), anyString(), anyString());
    }
}
