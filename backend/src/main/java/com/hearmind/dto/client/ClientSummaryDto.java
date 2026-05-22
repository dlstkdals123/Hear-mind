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
@Schema(description = "내담자 요약 정보")
public class ClientSummaryDto {

    @Schema(description = "이름", example = "김민수")
    private String name;

    @Schema(description = "나이", example = "19")
    private Integer age;

    @Schema(description = "성별", example = "남성")
    private String gender;

    @Schema(description = "총 상담 횟수", example = "12")
    private Integer totalSessions;

    @Schema(description = "최근 상담일", example = "2024.12.15")
    private String lastSession;
}
