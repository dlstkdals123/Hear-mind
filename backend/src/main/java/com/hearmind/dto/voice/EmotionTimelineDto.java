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
@Schema(description = "감정 타임라인 (초 단위 감정 점수 배열)")
public class EmotionTimelineDto {

    @Schema(description = "중립 감정 점수 배열")
    private List<Number> neutral;

    @Schema(description = "행복 감정 점수 배열")
    private List<Number> happiness;

    @Schema(description = "분노 감정 점수 배열")
    private List<Number> anger;

    @Schema(description = "슬픔 감정 점수 배열")
    private List<Number> sadness;

    @Schema(description = "내담자 발화 구간 마스크 (1=내담자, 0=비내담자)")
    @JsonProperty("client_mask")
    private List<Number> clientMask;

    public static EmotionTimelineDto fromMap(Map<String, ?> map) {
        EmotionTimelineDto dto = new EmotionTimelineDto();
        dto.setNeutral(toNumberList(map.get("neutral")));
        dto.setHappiness(toNumberList(map.get("happiness")));
        dto.setAnger(toNumberList(map.get("anger")));
        dto.setSadness(toNumberList(map.get("sadness")));
        dto.setClientMask(toNumberList(map.get("client_mask")));
        return dto;
    }

    @SuppressWarnings("unchecked")
    private static List<Number> toNumberList(Object value) {
        if (value instanceof List<?> list) {
            return (List<Number>) list;
        }
        return List.of();
    }
}
