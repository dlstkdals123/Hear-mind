package com.hearmind.repository;

import com.hearmind.entity.EmotionPeak;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmotionPeakRepository extends JpaRepository<EmotionPeak, Long> {
    List<EmotionPeak> findByVoiceIdOrderBySortOrderAsc(Long voiceId);
    void deleteByVoiceId(Long voiceId);
}
