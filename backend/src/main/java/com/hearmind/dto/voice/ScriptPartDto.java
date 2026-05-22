package com.hearmind.dto.voice;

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
@Schema(description = "상담 스크립트 파트")
public class ScriptPartDto {

    @Schema(description = "파트 이름", example = "상담 시작")
    private String part;

    @Schema(description = "세그먼트 목록")
    private List<VoiceSegmentDto> segments;
}
