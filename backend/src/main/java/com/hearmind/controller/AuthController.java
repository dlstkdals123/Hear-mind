package com.hearmind.controller;

import com.hearmind.dto.auth.CheckEmailResponse;
import com.hearmind.dto.auth.LoginResponse;
import com.hearmind.dto.auth.RegisterRequest;
import com.hearmind.dto.auth.RegisterResponse;
import com.hearmind.dto.common.ErrorResponse;
import com.hearmind.dto.common.MessageResponse;
import com.hearmind.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Auth", description = "인증 API")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "로그인", description = "이메일과 비밀번호로 로그인하고 access_token을 발급합니다.")
    @SecurityRequirements
    @Parameters({
            @Parameter(name = "email", required = true, description = "이메일", example = "test@hearmind.com"),
            @Parameter(name = "password", required = true, description = "비밀번호", example = "password123")
    })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 실패",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<LoginResponse> login(
            @RequestParam("email") String email,
            @RequestParam("password") String password) {
        return ResponseEntity.ok(authService.login(email, password));
    }

    @PostMapping("/register")
    @Operation(summary = "회원가입", description = "새 상담사 계정을 등록합니다. email, password, name은 필수입니다.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "회원가입 성공",
                    content = @Content(schema = @Schema(implementation = RegisterResponse.class))),
            @ApiResponse(responseCode = "409", description = "이메일 중복",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<RegisterResponse> register(@ParameterObject @ModelAttribute RegisterRequest request) {
        return ResponseEntity.ok(authService.register(
                request.getEmail(), request.getPassword(), request.getName(), request.getGender()));
    }

    @GetMapping("/check-email")
    @Operation(summary = "이메일 중복 확인")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "확인 결과",
            content = @Content(schema = @Schema(implementation = CheckEmailResponse.class)))
    public ResponseEntity<CheckEmailResponse> checkEmail(
            @Parameter(name = "email", in = ParameterIn.QUERY, required = true)
            @RequestParam("email") String email) {
        return ResponseEntity.ok(authService.checkEmail(email));
    }

    @DeleteMapping("/user/me")
    @Operation(summary = "회원 탈퇴")
    @SecurityRequirement(name = "BearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "탈퇴 완료",
                    content = @Content(schema = @Schema(implementation = MessageResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 필요",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<MessageResponse> deleteUser(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        authService.deleteUser(userId);
        return ResponseEntity.ok(new MessageResponse("Deleted"));
    }
}
