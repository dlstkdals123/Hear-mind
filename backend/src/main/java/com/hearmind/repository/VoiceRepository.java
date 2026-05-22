package com.hearmind.repository;

import com.hearmind.entity.Voice;
import com.hearmind.entity.VoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VoiceRepository extends JpaRepository<Voice, Long> {
    List<Voice> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Voice> findByCategoryIdOrderByCreatedAtDesc(Long categoryId);
    List<Voice> findByCategoryIdAndStatusOrderByCreatedAtAsc(Long categoryId, VoiceStatus status);
    long countByCategoryId(Long categoryId);
    Optional<Voice> findTopByCategoryIdOrderByCreatedAtDesc(Long categoryId);
}
