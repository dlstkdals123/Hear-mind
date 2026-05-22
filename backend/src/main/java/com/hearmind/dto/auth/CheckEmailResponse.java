package com.hearmind.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "이메일 중복 확인 응답")
public class CheckEmailResponse {

    @Schema(description = "사용 가능 여부", example = "true")
    private boolean available;

    @Schema(description = "안내 메시지 (중복 시)", example = "이미 사용 중인 이메일입니다.")
    private String message;
}
