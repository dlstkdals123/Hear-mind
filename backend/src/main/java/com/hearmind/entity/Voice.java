package com.hearmind.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "voices")
@Getter
@Setter
public class Voice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Long categoryId;

    private Long userId;

    private Integer durationSec;

    @Column(length = 500)
    private String previewText;

    private Integer sessionNumber;

    @Column(length = 1000)
    private String filePath;

    @Column(length = 100)
    private String categoryNameLabel;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VoiceStatus status = VoiceStatus.PENDING;

    @Column(length = 2000)
    private String errorMessage;
}
