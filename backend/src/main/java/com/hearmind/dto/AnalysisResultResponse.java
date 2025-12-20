package com.hearmind.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 분석 결과 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResultResponse {
    private String sessionId;
    private String overallSentiment;
    private String summary;
    private List<String> emotionCauses;
    private List<CoachingTip> coachingTips;
    private List<TimelineBlock> timeline;
    private String totalDuration;
    private LocalDateTime analyzedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimelineBlock {
        private Integer blockId;
        private String startTime;
        private String endTime;
        private String transcript;
        private String emotion;
        private Double confidence;
        private ModalityScores modalityScores;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModalityScores {
        private Double audio;
        private Double text;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CoachingTip {
        private String category;
        private String tip;
    }
}
