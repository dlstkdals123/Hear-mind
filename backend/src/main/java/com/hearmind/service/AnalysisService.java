package com.hearmind.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hearmind.dto.AnalysisResultResponse;
import com.hearmind.dto.TaskStatusResponse;
import com.hearmind.dto.UploadResponse;
import com.hearmind.entity.AnalysisTask;
import com.hearmind.entity.AnalysisTask.TaskStatus;
import com.hearmind.grpc.AnalysisResponse;
import com.hearmind.grpc.GrpcClientService;
import com.hearmind.repository.AnalysisTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 분석 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final AnalysisTaskRepository taskRepository;
    private final GrpcClientService grpcClientService;
    private final ObjectMapper objectMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    /**
     * 오디오 파일 업로드 및 분석 시작
     */
    public UploadResponse uploadAndAnalyze(
            MultipartFile file,
            String clientName,
            String counselorName,
            String sessionDate,
            String notes) throws IOException {

        // 파일 저장
        String taskId = UUID.randomUUID().toString();
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String savedFilename = taskId + "." + extension;
        Path savedPath = Paths.get(uploadDir, savedFilename);

        Files.copy(file.getInputStream(), savedPath);
        log.info("Saved audio file: {}", savedPath);

        // DB에 작업 생성
        AnalysisTask task = AnalysisTask.builder()
                .id(taskId)
                .status(TaskStatus.PENDING)
                .progress(0.0)
                .originalFilename(originalFilename)
                .savedFilepath(savedPath.toString())
                .clientName(clientName)
                .counselorName(counselorName)
                .sessionDate(sessionDate)
                .notes(notes)
                .build();

        taskRepository.save(task);
        log.info("Created analysis task: {}", taskId);

        // 비동기로 분석 시작
        processAnalysisAsync(taskId, savedPath.toString());

        return UploadResponse.builder()
                .taskId(taskId)
                .message("파일 업로드 완료. 분석이 시작되었습니다.")
                .filename(originalFilename)
                .status("PROCESSING")
                .build();
    }

    /**
     * 비동기 분석 처리
     */
    @Async
    public void processAnalysisAsync(String taskId, String filepath) {
        log.info("Starting async analysis for task: {}", taskId);

        try {
            // 상태 업데이트: PROCESSING
            updateTaskStatus(taskId, TaskStatus.PROCESSING, 0.1, "분석을 시작합니다...");

            // gRPC로 Python AI 서비스 호출
            Path audioPath = Paths.get(filepath);
            AnalysisResponse response = grpcClientService.analyzeAudio(taskId, audioPath);

            if (response.getSuccess()) {
                // 결과 저장
                AnalysisResultResponse result = convertToResultResponse(response);
                String resultJson = objectMapper.writeValueAsString(result);

                Optional<AnalysisTask> taskOpt = taskRepository.findById(taskId);
                if (taskOpt.isPresent()) {
                    AnalysisTask task = taskOpt.get();
                    task.setStatus(TaskStatus.COMPLETED);
                    task.setProgress(1.0);
                    task.setResultJson(resultJson);
                    task.setCompletedAt(LocalDateTime.now());
                    taskRepository.save(task);
                }

                log.info("Analysis completed for task: {}", taskId);
            } else {
                updateTaskStatus(taskId, TaskStatus.FAILED, 0.0, response.getErrorMessage());
                log.error("Analysis failed for task: {} - {}", taskId, response.getErrorMessage());
            }

        } catch (Exception e) {
            log.error("Error during analysis for task: {}", taskId, e);
            updateTaskStatus(taskId, TaskStatus.FAILED, 0.0, e.getMessage());
        }
    }

    /**
     * 작업 상태 조회
     */
    public Optional<TaskStatusResponse> getTaskStatus(String taskId) {
        return taskRepository.findById(taskId)
                .map(task -> TaskStatusResponse.builder()
                        .taskId(task.getId())
                        .status(task.getStatus().name())
                        .progress(task.getProgress())
                        .message(task.getMessage())
                        .createdAt(task.getCreatedAt())
                        .updatedAt(task.getUpdatedAt())
                        .build());
    }

    /**
     * 분석 결과 조회
     */
    public Optional<AnalysisResultResponse> getAnalysisResult(String taskId) {
        return taskRepository.findById(taskId)
                .filter(task -> task.getStatus() == TaskStatus.COMPLETED)
                .map(task -> {
                    try {
                        return objectMapper.readValue(task.getResultJson(), AnalysisResultResponse.class);
                    } catch (JsonProcessingException e) {
                        log.error("Failed to parse result JSON for task: {}", taskId, e);
                        return null;
                    }
                });
    }

    /**
     * 작업 존재 여부 확인
     */
    public boolean taskExists(String taskId) {
        return taskRepository.existsById(taskId);
    }

    /**
     * 작업 조회
     */
    public Optional<AnalysisTask> getTask(String taskId) {
        return taskRepository.findById(taskId);
    }

    private void updateTaskStatus(String taskId, TaskStatus status, Double progress, String message) {
        taskRepository.findById(taskId).ifPresent(task -> {
            task.setStatus(status);
            task.setProgress(progress);
            task.setMessage(message);
            taskRepository.save(task);
        });
    }

    private String getFileExtension(String filename) {
        if (filename == null)
            return "wav";
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex > 0 ? filename.substring(dotIndex + 1).toLowerCase() : "wav";
    }

    private AnalysisResultResponse convertToResultResponse(AnalysisResponse response) {
        return AnalysisResultResponse.builder()
                .sessionId(response.getSessionId())
                .overallSentiment(response.getOverallSentiment())
                .summary(response.getSummary())
                .emotionCauses(response.getEmotionCausesList())
                .coachingTips(response.getCoachingTipsList().stream()
                        .map(tip -> AnalysisResultResponse.CoachingTip.builder()
                                .category(tip.getCategory())
                                .tip(tip.getTip())
                                .build())
                        .collect(Collectors.toList()))
                .timeline(response.getTimelineList().stream()
                        .map(block -> AnalysisResultResponse.TimelineBlock.builder()
                                .blockId(block.getBlockId())
                                .startTime(block.getStartTime())
                                .endTime(block.getEndTime())
                                .transcript(block.getTranscript())
                                .emotion(block.getEmotion())
                                .confidence((double) block.getConfidence())
                                .modalityScores(AnalysisResultResponse.ModalityScores.builder()
                                        .audio((double) block.getModalityScores().getAudio())
                                        .text((double) block.getModalityScores().getText())
                                        .build())
                                .build())
                        .collect(Collectors.toList()))
                .totalDuration(response.getTotalDuration())
                .analyzedAt(LocalDateTime.now())
                .build();
    }
}
