package com.hearmind.dto.voice;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "상담 목록 항목")
public class VoiceListItemDto {

    @JsonProperty("voice_id")
    @Schema(description = "상담 녹음 ID", example = "1")
    private Long voiceId;

    @Schema(description = "상담 제목", example = "학업 스트레스")
    private String name;

    @JsonProperty("client_id")
    @Schema(description = "내담자 ID", example = "1")
    private Long clientId;

    @JsonProperty("emotion_label")
    @Schema(description = "주요 감정 라벨", example = "긴장, 불안")
    private String emotionLabel;

    @JsonProperty("created_at")
    @Schema(description = "생성 일시 (ISO 8601)", example = "2024-12-15T05:00:00.000Z")
    private String createdAt;

    @JsonProperty("duration_sec")
    @Schema(description = "녹음 길이 (초)", example = "2700")
    private Integer durationSec;

    @JsonProperty("preview_text")
    @Schema(description = "상담 내용 미리보기", example = "모의고사 성적이 계속 안 나와서...")
    private String previewText;

    @JsonProperty("client_name")
    @Schema(description = "내담자 이름", example = "김민수")
    private String clientName;

    @JsonProperty("session_number")
    @Schema(description = "회차 번호", example = "12")
    private Integer sessionNumber;
}
