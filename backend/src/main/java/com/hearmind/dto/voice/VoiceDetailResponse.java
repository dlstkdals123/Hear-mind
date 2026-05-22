package com.hearmind.dto.voice;

import com.fasterxml.jackson.annotation.JsonProperty;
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
@Schema(description = "상담 상세 분석 응답")
public class VoiceDetailResponse {

    @JsonProperty("voice_id")
    @Schema(description = "상담 녹음 ID", example = "1")
    private Long voiceId;

    @JsonProperty("voice_name")
    @Schema(description = "상담 제목", example = "학업 스트레스")
    private String voiceName;

    @JsonProperty("session_label")
    @Schema(description = "내담자 · 회차 라벨", example = "김민수 · 12회차 상담")
    private String sessionLabel;

    @JsonProperty("voice_created_at")
    @Schema(description = "생성 일시 (ISO 8601)")
    private String voiceCreatedAt;

    @JsonProperty("voice_duration")
    @Schema(description = "녹음 길이 (초)", example = "2700")
    private Integer voiceDuration;

    @Schema(description = "감정 타임라인")
    private EmotionTimelineDto emotionTimeline;

    @Schema(description = "AI 분석 결과")
    private AnalysisSectionDto analysis;

    @Schema(description = "상담 스크립트")
    private List<ScriptPartDto> scripts;
}
