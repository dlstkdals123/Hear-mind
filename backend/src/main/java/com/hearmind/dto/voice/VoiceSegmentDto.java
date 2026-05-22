package com.hearmind.dto.voice;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "상담 스크립트 세그먼트")
public class VoiceSegmentDto {

    @JsonProperty("segment_id")
    @Schema(description = "세그먼트 ID", example = "101")
    private Long segmentId;

    @Schema(description = "화자", example = "내담자")
    private String speaker;

    @Schema(description = "감정 피크 여부", example = "false")
    private Boolean isPeak;

    @Schema(description = "발화 텍스트")
    private String text;

    @Schema(description = "시작 시각 (초)", example = "0")
    private Integer start;

    @JsonProperty("segment_url")
    @Schema(description = "세그먼트 오디오 URL", example = "")
    private String segmentUrl;

    @JsonProperty("dB_list")
    @Schema(description = "데시벨 목록")
    private List<Number> dbList;

    @Schema(description = "음성 지표 (피치, 속도 등)")
    private Map<String, Object> metrics;

    @Schema(description = "피드백", example = "")
    private String feedback;
}
