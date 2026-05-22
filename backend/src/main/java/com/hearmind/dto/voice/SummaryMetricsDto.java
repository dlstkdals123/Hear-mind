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
@Schema(description = "음성 분석 지표")
public class SummaryMetricsDto {

    @Schema(description = "평균 피치 (Hz)", example = "245.8")
    private Double avgPitchHz;

    @Schema(description = "평균 발화 속도 (WPM)", example = "168.5")
    private Double avgRateWpm;

    @Schema(description = "감정 변동성", example = "62.3")
    private Double emotionVariability;
}
