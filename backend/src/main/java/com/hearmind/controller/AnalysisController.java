package com.hearmind.controller;

import com.hearmind.dto.AnalysisResultResponse;
import com.hearmind.dto.ErrorResponse;
import com.hearmind.dto.TaskStatusResponse;
import com.hearmind.dto.UploadResponse;
import com.hearmind.entity.AnalysisTask;
import com.hearmind.service.AnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/**
 * 분석 API 컨트롤러
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Analysis", description = "오디오 감정 분석 API")
public class AnalysisController {

    private final AnalysisService analysisService;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("wav", "mp3", "m4a", "ogg", "flac");

    /**
     * 오디오 파일 업로드
     */
    @Operation(summary = "오디오 파일 업로드", description = "오디오 파일(.wav, .mp3 등)을 업로드하고 분석을 시작합니다. Task ID가 반환됩니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "업로드 성공", content = @Content(schema = @Schema(implementation = UploadResponse.class))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadAudio(
            @Parameter(description = "오디오 파일 (.wav, .mp3, .m4a, .ogg, .flac)") @RequestParam("file") MultipartFile file,

            @Parameter(description = "내담자 이름 (선택)") @RequestParam(value = "clientName", required = false) String clientName,

            @Parameter(description = "상담사 이름 (선택)") @RequestParam(value = "counselorName", required = false) String counselorName,

            @Parameter(description = "상담 날짜 (선택)") @RequestParam(value = "sessionDate", required = false) String sessionDate,

            @Parameter(description = "메모 (선택)") @RequestParam(value = "notes", required = false) String notes) {
        // 파일 검증
        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse("파일이 비어있습니다", null));
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !isValidAudioFile(filename)) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(
                            "지원하지 않는 파일 형식입니다",
                            "지원 형식: " + String.join(", ", ALLOWED_EXTENSIONS)));
        }

        try {
            UploadResponse response = analysisService.uploadAndAnalyze(
                    file, clientName, counselorName, sessionDate, notes);
            return ResponseEntity.ok(response);

        } catch (IOException e) {
            log.error("File upload failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("파일 저장 실패", e.getMessage()));
        }
    }

    /**
     * 작업 상태 조회
     */
    @Operation(summary = "작업 상태 조회", description = "Task ID로 분석 작업의 현재 상태를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상태 조회 성공", content = @Content(schema = @Schema(implementation = TaskStatusResponse.class))),
            @ApiResponse(responseCode = "404", description = "작업을 찾을 수 없음", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/status/{taskId}")
    public ResponseEntity<?> getTaskStatus(
            @Parameter(description = "작업 ID") @PathVariable String taskId) {
        Optional<TaskStatusResponse> status = analysisService.getTaskStatus(taskId);

        if (status.isPresent()) {
            return ResponseEntity.ok(status.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("작업을 찾을 수 없습니다", taskId));
        }
    }

    /**
     * 분석 결과 조회
     */
    @Operation(summary = "분석 결과 조회", description = "완료된 분석 작업의 결과를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "결과 조회 성공", content = @Content(schema = @Schema(implementation = AnalysisResultResponse.class))),
            @ApiResponse(responseCode = "202", description = "분석 진행 중"),
            @ApiResponse(responseCode = "404", description = "작업을 찾을 수 없음", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "분석 실패", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/result/{taskId}")
    public ResponseEntity<?> getAnalysisResult(
            @Parameter(description = "작업 ID") @PathVariable String taskId) {
        if (!analysisService.taskExists(taskId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("작업을 찾을 수 없습니다", taskId));
        }

        Optional<AnalysisTask> taskOpt = analysisService.getTask(taskId);
        if (taskOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("작업을 찾을 수 없습니다", taskId));
        }

        AnalysisTask task = taskOpt.get();

        switch (task.getStatus()) {
            case FAILED:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ErrorResponse("분석 실패", task.getMessage()));

            case PENDING:
            case PROCESSING:
                return ResponseEntity.status(HttpStatus.ACCEPTED)
                        .body(new ErrorResponse(
                                "분석 진행 중",
                                String.format("진행률: %.1f%%", task.getProgress() * 100)));

            case COMPLETED:
                Optional<AnalysisResultResponse> result = analysisService.getAnalysisResult(taskId);
                if (result.isPresent()) {
                    return ResponseEntity.ok(result.get());
                } else {
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(new ErrorResponse("결과를 불러올 수 없습니다", null));
                }

            default:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ErrorResponse("알 수 없는 상태", task.getStatus().name()));
        }
    }

    private boolean isValidAudioFile(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex <= 0) {
            return false;
        }
        String extension = filename.substring(dotIndex + 1).toLowerCase();
        return ALLOWED_EXTENSIONS.contains(extension);
    }
}
