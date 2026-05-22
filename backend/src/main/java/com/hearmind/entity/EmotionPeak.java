package com.hearmind.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "emotion_peaks")
@Getter
@Setter
public class EmotionPeak {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long voiceId;

    private String emotion;

    private String emoji;

    private String timeRange;

    private Double intensity;

    @Column(length = 500)
    private String triggerText;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 500)
    private String voiceFeatures;

    private Integer sortOrder = 0;
}
