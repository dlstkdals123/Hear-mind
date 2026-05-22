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
@Schema(description = "상담 목록 응답")
public class VoiceListResponse {

    @Schema(description = "상담 목록")
    private List<VoiceListItemDto> voices;
}
