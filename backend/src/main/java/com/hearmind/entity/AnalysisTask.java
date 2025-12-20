package com.hearmind.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 분석 작업 엔티티
 */
@Entity
@Table(name = "analysis_tasks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisTask {

    @Id
    @Column(length = 36)
    private String id;

    /**
     * 작업 상태: PENDING, PROCESSING, COMPLETED, FAILED
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    /**
     * 진행률 (0.0 ~ 1.0)
     */
    @Column(nullable = false)
    private Double progress;

    /**
     * 상태 메시지
     */
    @Column(columnDefinition = "TEXT")
    private String message;

    /**
     * 원본 파일명
     */
    @Column(nullable = false)
    private String originalFilename;

    /**
     * 저장된 파일 경로
     */
    @Column(nullable = false)
    private String savedFilepath;

    /**
     * 내담자 이름
     */
    private String clientName;

    /**
     * 상담사 이름
     */
    private String counselorName;

    /**
     * 상담 날짜
     */
    private String sessionDate;

    /**
     * 메모
     */
    @Column(columnDefinition = "TEXT")
    private String notes;

    /**
     * 분석 결과 (JSON)
     */
    @Column(columnDefinition = "CLOB")
    private String resultJson;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = TaskStatus.PENDING;
        }
        if (progress == null) {
            progress = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum TaskStatus {
        PENDING,
        PROCESSING,
        COMPLETED,
        FAILED
    }
}
