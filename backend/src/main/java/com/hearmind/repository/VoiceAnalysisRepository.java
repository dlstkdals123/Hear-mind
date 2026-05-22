package com.hearmind.repository;

import com.hearmind.entity.VoiceAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VoiceAnalysisRepository extends JpaRepository<VoiceAnalysis, Long> {
    Optional<VoiceAnalysis> findByVoiceId(Long voiceId);
    void deleteByVoiceId(Long voiceId);
}
