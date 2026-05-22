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
@Schema(description = "상담 제안 섹션")
public class SuggestionsSectionDto {

    @Schema(description = "섹션 제목", example = "상담 제안")
    private String title;

    @Schema(description = "제안 항목 목록")
    private List<String> items;
}
