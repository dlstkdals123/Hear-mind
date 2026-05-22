package com.hearmind.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "voice_segments")
@Getter
@Setter
public class VoiceSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long voiceId;

    private String part;

    @Column(nullable = false)
    private String speaker;

    @Column(columnDefinition = "TEXT")
    private String text;

    private Double startSec;

    private Double endSec;

    @Column(columnDefinition = "TEXT")
    private String emotionsJson;

    @Column(columnDefinition = "TEXT")
    private String metricsJson;

    @Column(columnDefinition = "TEXT")
    private String dbListJson;

    private Boolean isPeak = false;

    private Integer sortOrder = 0;
}
