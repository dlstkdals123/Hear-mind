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
@Schema(description = "음성 업로드 및 분석 응답")
public class VoiceAnalyzeResponse {

    @JsonProperty("voice_id")
    @Schema(description = "생성된 상담 녹음 ID", example = "1")
    private Long voiceId;

    @JsonProperty("user_id")
    @Schema(description = "상담사 ID — SSE 진행률 구독 시 `/voice/progress/{user_id}`에 사용", example = "1")
    private Long userId;

    @Schema(description = "결과 메시지", example = "Analysis completed")
    private String message;
}
