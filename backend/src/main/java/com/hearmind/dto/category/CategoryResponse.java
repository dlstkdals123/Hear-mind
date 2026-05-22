package com.hearmind.dto.category;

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
@Schema(description = "내담자 정보")
public class CategoryResponse {

    @JsonProperty("client_id")
    @Schema(description = "내담자 ID", example = "1")
    private Long clientId;

    @Schema(description = "이름", example = "김민수")
    private String name;

    @Schema(description = "나이", example = "19")
    private Integer age;

    @Schema(description = "성별", example = "남성")
    private String gender;

    @JsonProperty("totalSessions")
    @Schema(description = "총 상담 횟수", example = "12")
    private Long totalSessions;

    @JsonProperty("lastSession")
    @Schema(description = "최근 상담일 (없으면 -)", example = "2024.12.15")
    private String lastSession;
}
