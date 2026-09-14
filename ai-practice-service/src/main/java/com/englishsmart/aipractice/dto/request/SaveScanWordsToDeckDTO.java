package com.englishsmart.aipractice.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveScanWordsToDeckDTO {

    @NotNull(message = "ID bộ thẻ không được để trống")
    private Long deckId;

    @NotNull(message = "Danh sách ID vật thể được nhận diện không được để trống")
    private List<Long> detectedObjectIds;
}
