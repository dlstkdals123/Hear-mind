package com.hearmind.dto.client;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "주제 패턴")
public class TopicPatternDto {

    @Schema(description = "주제", example = "학업 스트레스")
    private String topic;

    @Schema(description = "빈도", example = "5")
    private Integer frequency;

    @Schema(description = "설명")
    private String description;
}
