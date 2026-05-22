package com.hearmind.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "voice_analyses")
@Getter
@Setter
public class VoiceAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long voiceId;

    @Column(columnDefinition = "TEXT")
    private String emotionTimelineJson;

    @Column(columnDefinition = "TEXT")
    private String summaryContent;

    @Column(columnDefinition = "TEXT")
    private String suggestionsJson;

    @Column(columnDefinition = "TEXT")
    private String metricsJson;
}
