package com.hearmind.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hearmind.dto.client.*;
import com.hearmind.entity.*;
import com.hearmind.repository.EmotionPeakRepository;
import com.hearmind.repository.VoiceAnalysisRepository;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ClientReportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd")
            .withZone(ZoneId.systemDefault());

    private final CategoryService categoryService;
    private final VoiceService voiceService;
    private final VoiceAnalysisRepository analysisRepository;
    private final EmotionPeakRepository peakRepository;
    private final AiClientService aiClientService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ClientReportService(
            CategoryService categoryService,
            VoiceService voiceService,
            VoiceAnalysisRepository analysisRepository,
            EmotionPeakRepository peakRepository,
            AiClientService aiClientService) {
        this.categoryService = categoryService;
        this.voiceService = voiceService;
        this.analysisRepository = analysisRepository;
        this.peakRepository = peakRepository;
        this.aiClientService = aiClientService;
    }

    public ClientReportResponse getClientReport(Long userId, Long clientId) {
        Category category = categoryService.getOwnedCategory(userId, clientId);
        List<Voice> sessions = voiceService.getCompletedVoicesByCategory(clientId);

        ClientSummaryDto summary = new ClientSummaryDto(
                category.getName(),
                category.getAge(),
                category.getGender(),
                sessions.size(),
                sessions.isEmpty() ? "-"
                        : DATE_FMT.format(sessions.get(sessions.size() - 1).getCreatedAt()));

        List<Map<String, Object>> sessionPayloads = new ArrayList<>();
        List<SessionListItemDto> sessionList = new ArrayList<>();

        for (Voice v : sessions) {
            VoiceAnalysis analysis = analysisRepository.findByVoiceId(v.getId()).orElse(null);
            if (analysis != null) {
                try {
                    Map<String, Object> sessionData = new LinkedHashMap<>();
                    sessionData.put("voice_id", v.getId());
                    sessionData.put("session_number", v.getSessionNumber());
                    sessionData.put("category_name", v.getName());
                    sessionData.put("name", v.getName());
                    sessionData.put("emotionTimeline", objectMapper.readValue(
                            analysis.getEmotionTimelineJson(), new TypeReference<Map<String, Object>>() {
                            }));
                    sessionData.put("summary_content", analysis.getSummaryContent());

                    List<Map<String, Object>> peaks = new ArrayList<>();
                    for (EmotionPeak p : peakRepository.findByVoiceIdOrderBySortOrderAsc(v.getId())) {
                        Map<String, Object> pm = new LinkedHashMap<>();
                        pm.put("emotion", p.getEmotion());
                        pm.put("timeRange", p.getTimeRange());
                        pm.put("intensity", p.getIntensity());
                        peaks.add(pm);
                    }
                    sessionData.put("emotion_peaks", peaks);
                    sessionPayloads.add(sessionData);
                } catch (Exception ignored) {
                }
            }

            sessionList.add(new SessionListItemDto(
                    v.getId(),
                    v.getName(),
                    deriveEmotionLabel(v.getId()),
                    v.getCreatedAt().toString(),
                    v.getDurationSec(),
                    v.getSessionNumber()));
        }

        ClientReportResponse response = new ClientReportResponse();
        response.setSummary(summary);
        response.setSessions(sessionList);

        if (!sessionPayloads.isEmpty()) {
            try {
                Map<String, Object> aiRequest = new LinkedHashMap<>();
                aiRequest.put("client_id", clientId);
                aiRequest.put("sessions", sessionPayloads);

                JsonNode aiResult = aiClientService.generateClientReport(aiRequest);
                response.setTopicChart(objectMapper.convertValue(aiResult.get("topicChart"), TopicChartDto.class));
                response.setEmotionTrend(
                        objectMapper.convertValue(aiResult.get("emotionTrend"), EmotionTrendDto.class));
                response.setAnalysisText(aiResult.path("analysisText").asText(""));
                response.setPositiveChanges(objectMapper.convertValue(aiResult.get("positiveChanges"),
                        new TypeReference<List<String>>() {
                        }));
                response.setAttentionAreas(objectMapper.convertValue(aiResult.get("attentionAreas"),
                        new TypeReference<List<String>>() {
                        }));
                response.setTopicPatterns(objectMapper.convertValue(aiResult.get("topicPatterns"),
                        new TypeReference<List<TopicPatternDto>>() {
                        }));
            } catch (Exception e) {
                applyDefaults(response, sessions);
                response.setAnalysisText("분석 데이터가 부족하거나 AI 서버에 연결할 수 없습니다.");
            }
        } else {
            applyDefaults(response, sessions);
            response.setAnalysisText("아직 완료된 상담 분석이 없습니다.");
        }

        return response;
    }

    private void applyDefaults(ClientReportResponse response, List<Voice> sessions) {
        response.setTopicChart(new TopicChartDto(List.of(), List.of()));
        response.setEmotionTrend(defaultEmotionTrend(sessions));
        response.setPositiveChanges(List.of());
        response.setAttentionAreas(List.of());
        response.setTopicPatterns(List.of());
    }

    private String deriveEmotionLabel(Long voiceId) {
        return peakRepository.findByVoiceIdOrderBySortOrderAsc(voiceId).stream()
                .map(EmotionPeak::getEmotion)
                .distinct()
                .reduce((a, b) -> a + ", " + b)
                .orElse("분석 중");
    }

    private EmotionTrendDto defaultEmotionTrend(List<Voice> sessions) {
        List<String> labels = new ArrayList<>();
        for (Voice v : sessions) {
            labels.add(v.getSessionNumber() + "회");
        }
        return new EmotionTrendDto(labels, List.of(), List.of(), List.of(), List.of());
    }
}
