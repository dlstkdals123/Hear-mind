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
@Schema(description = "회차별 감정 추이")
public class EmotionTrendDto {

    @Schema(description = "회차 라벨", example = "[\"1회\", \"2회\"]")
    private List<String> labels;

    @Schema(description = "중립 감정 추이")
    private List<Number> neutral;

    @Schema(description = "분노 감정 추이")
    private List<Number> anger;

    @Schema(description = "슬픔 감정 추이")
    private List<Number> sadness;

    @Schema(description = "행복 감정 추이")
    private List<Number> happiness;
}
