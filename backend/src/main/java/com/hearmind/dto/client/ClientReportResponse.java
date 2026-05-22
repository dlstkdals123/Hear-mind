package com.hearmind.dto.client;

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
@Schema(description = "내담자 종합 리포트 응답")
public class ClientReportResponse {

    @Schema(description = "내담자 요약")
    private ClientSummaryDto summary;

    @Schema(description = "상담 세션 목록")
    private List<SessionListItemDto> sessions;

    @Schema(description = "주제 분포 차트")
    private TopicChartDto topicChart;

    @Schema(description = "회차별 감정 추이")
    private EmotionTrendDto emotionTrend;

    @Schema(description = "AI 종합 분석 텍스트")
    private String analysisText;

    @Schema(description = "긍정적 변화 목록")
    private List<String> positiveChanges;

    @Schema(description = "주의 영역 목록")
    private List<String> attentionAreas;

    @Schema(description = "주제 패턴 목록")
    private List<TopicPatternDto> topicPatterns;
}
