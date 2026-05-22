package com.hearmind.repository;

import com.hearmind.entity.VoiceSegment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VoiceSegmentRepository extends JpaRepository<VoiceSegment, Long> {
    List<VoiceSegment> findByVoiceIdOrderBySortOrderAscStartSecAsc(Long voiceId);
    void deleteByVoiceId(Long voiceId);
}
