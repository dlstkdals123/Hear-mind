package com.hearmind.grpc;

import com.hearmind.grpc.AnalysisRequest;
import com.hearmind.grpc.AnalysisResponse;
import com.hearmind.grpc.AnalysisServiceGrpc;
import com.hearmind.grpc.AnalysisConfig;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.protobuf.ByteString;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Python AI 서비스와 gRPC 통신하는 클라이언트
 */
@Slf4j
@Service
public class GrpcClientService {

    @Value("${grpc.client.ai-service.host:localhost}")
    private String aiServiceHost;

    @Value("${grpc.client.ai-service.port:50051}")
    private int aiServicePort;

    private ManagedChannel channel;
    private AnalysisServiceGrpc.AnalysisServiceBlockingStub blockingStub;

    @PostConstruct
    public void init() {
        log.info("Initializing gRPC client to {}:{}", aiServiceHost, aiServicePort);
        channel = ManagedChannelBuilder.forAddress(aiServiceHost, aiServicePort)
                .usePlaintext()
                .build();
        blockingStub = AnalysisServiceGrpc.newBlockingStub(channel);
    }

    @PreDestroy
    public void shutdown() throws InterruptedException {
        if (channel != null) {
            channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    /**
     * 오디오 파일 분석 요청
     */
    public AnalysisResponse analyzeAudio(String taskId, Path audioFilePath) {
        try {
            byte[] audioData = Files.readAllBytes(audioFilePath);
            String fileFormat = getFileFormat(audioFilePath.toString());

            AnalysisConfig config = AnalysisConfig.newBuilder()
                    .setBlockDurationSeconds(5)
                    .setConfidenceThreshold(0.6f)
                    .setIncludeTranscript(true)
                    .setIncludeCoachingTips(true)
                    .build();

            AnalysisRequest request = AnalysisRequest.newBuilder()
                    .setTaskId(taskId)
                    .setAudioData(ByteString.copyFrom(audioData))
                    .setFileFormat(fileFormat)
                    .setConfig(config)
                    .build();

            log.info("Sending analysis request for task: {}", taskId);
            AnalysisResponse response = blockingStub.analyzeAudio(request);
            log.info("Received analysis response for task: {}", taskId);

            return response;

        } catch (IOException e) {
            log.error("Failed to read audio file: {}", audioFilePath, e);
            return AnalysisResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Failed to read audio file: " + e.getMessage())
                    .build();
        } catch (StatusRuntimeException e) {
            log.error("gRPC call failed: {}", e.getStatus(), e);
            return AnalysisResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("AI service unavailable: " + e.getStatus().getDescription())
                    .build();
        }
    }

    private String getFileFormat(String filepath) {
        int dotIndex = filepath.lastIndexOf('.');
        if (dotIndex > 0) {
            return filepath.substring(dotIndex + 1).toLowerCase();
        }
        return "wav";
    }
}
