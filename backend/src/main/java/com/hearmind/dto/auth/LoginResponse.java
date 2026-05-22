package com.hearmind.dto.auth;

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
@Schema(description = "로그인 응답")
public class LoginResponse {

    @Schema(description = "결과 메시지", example = "Login successful")
    private String message;

    @Schema(description = "사용자 정보")
    private UserSummaryDto user;

    @JsonProperty("access_token")
    @Schema(description = "Bearer 액세스 토큰", example = "ce871b06-e9ff-4877-84a0-ad2e658f488f")
    private String accessToken;

    @JsonProperty("token_type")
    @Schema(description = "토큰 타입", example = "bearer")
    private String tokenType;
}
