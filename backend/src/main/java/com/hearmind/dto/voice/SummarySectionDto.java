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
@Schema(description = "종합 분석 요약")
public class SummarySectionDto {

    @Schema(description = "섹션 제목", example = "종합 분석")
    private String title;

    @Schema(description = "분석 내용")
    private String content;

    @Schema(description = "음성 분석 지표")
    private SummaryMetricsDto metrics;
}
