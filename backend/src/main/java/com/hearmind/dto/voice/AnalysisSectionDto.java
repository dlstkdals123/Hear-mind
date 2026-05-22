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
@Schema(description = "AI 분석 결과")
public class AnalysisSectionDto {

    @Schema(description = "종합 분석")
    private SummarySectionDto summary;

    @Schema(description = "감정 피크")
    private EmotionPeaksSectionDto emotionPeaks;

    @Schema(description = "상담 제안")
    private SuggestionsSectionDto suggestions;
}
