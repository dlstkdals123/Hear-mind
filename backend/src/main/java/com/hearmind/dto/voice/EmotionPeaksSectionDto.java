package com.hearmind.dto.voice;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "감정 피크 섹션")
public class EmotionPeaksSectionDto {

    @Schema(description = "섹션 제목", example = "감정 피크 구간")
    private String title;

    @Schema(description = "감정 피크 목록")
    private List<EmotionPeakDto> peaks;
}
