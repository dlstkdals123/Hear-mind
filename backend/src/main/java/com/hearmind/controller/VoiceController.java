package com.hearmind.controller;

import com.hearmind.dto.common.ErrorResponse;
import com.hearmind.dto.common.MessageResponse;
import com.hearmind.dto.voice.VoiceAnalyzeResponse;
import com.hearmind.dto.voice.VoiceDetailResponse;
import com.hearmind.dto.voice.VoiceListResponse;
import com.hearmind.service.VoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/voice")
@Tag(name = "Voice", description = "상담 녹음 API")
@SecurityRequirement(name = "BearerAuth")
public class VoiceController {

    private final VoiceService voiceService;

    public VoiceController(VoiceService voiceService) {
        this.voiceService = voiceService;
    }

    @GetMapping("/list")
    @Operation(summary = "상담 목록 조회", description = "client_id로 내담자별 필터링 가능")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상담 목록",
                    content = @Content(schema = @Schema(implementation = VoiceListResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 필요",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<VoiceListResponse> listVoices(
            HttpServletRequest request,
            @Parameter(name = "client_id", in = ParameterIn.QUERY, description = "내담자 ID (선택)")
            @RequestParam(value = "client_id", required = false) Long clientId) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(voiceService.listVoices(userId, clientId));
    }

    @GetMapping("/{voiceId}")
    @Operation(summary = "상담 상세 분석 조회")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상담 상세",
                    content = @Content(schema = @Schema(implementation = VoiceDetailResponse.class))),
            @ApiResponse(responseCode = "404", description = "상담 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<VoiceDetailResponse> getVoiceDetail(
            HttpServletRequest request,
            @Parameter(description = "상담 녹음 ID") @PathVariable Long voiceId) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(voiceService.getVoiceDetail(userId, voiceId));
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "음성 업로드 및 분석", description = "MP3/WAV 파일을 업로드하고 AI 분석을 수행합니다.")
    @RequestBody(content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
            schema = @Schema(type = "object", requiredProperties = {"file", "name", "client_id"})))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "분석 완료",
                    content = @Content(schema = @Schema(implementation = VoiceAnalyzeResponse.class))),
            @ApiResponse(responseCode = "500", description = "분석 실패",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<VoiceAnalyzeResponse> analyzeVoice(
            HttpServletRequest request,
            @Parameter(description = "음성 파일 (MP3/WAV)", required = true)
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "상담 제목", required = true, example = "학업 스트레스")
            @RequestParam("name") String name,
            @Parameter(description = "내담자 ID", required = true, example = "1")
            @RequestParam("client_id") Long clientId) throws Exception {

        Long userId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(voiceService.uploadAndAnalyze(file, name, clientId, userId));
    }

    @DeleteMapping("/{voiceId}")
    @Operation(summary = "상담 녹음 삭제")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "삭제 완료",
                    content = @Content(schema = @Schema(implementation = MessageResponse.class))),
            @ApiResponse(responseCode = "404", description = "상담 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<MessageResponse> deleteVoice(
            HttpServletRequest request,
            @Parameter(description = "상담 녹음 ID") @PathVariable Long voiceId) throws Exception {
        Long userId = (Long) request.getAttribute("currentUserId");
        voiceService.deleteVoice(userId, voiceId);
        return ResponseEntity.ok(new MessageResponse("Deleted"));
    }
}
