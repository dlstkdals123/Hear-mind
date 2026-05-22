package com.hearmind.dto.voice;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "감정 피크 구간")
public class EmotionPeakDto {

    @Schema(description = "감정 유형", example = "분노")
    private String emotion;

    @Schema(description = "이모지", example = "😤")
    private String emoji;

    @Schema(description = "시간 구간", example = "00:35 ~ 00:45")
    private String timeRange;

    @Schema(description = "강도 (0-100)", example = "80")
    private Double intensity;

    @Schema(description = "트리거 키워드/문구")
    private String trigger;

    @Schema(description = "설명")
    private String description;

    @Schema(description = "음성 특징 설명")
    private String voiceFeatures;
}
