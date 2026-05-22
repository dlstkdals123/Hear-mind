package com.hearmind.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hearmind.dto.voice.*;
import com.hearmind.entity.*;
import com.hearmind.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Service
public class VoiceService {

    private final VoiceRepository voiceRepository;
    private final VoiceSegmentRepository segmentRepository;
    private final VoiceAnalysisRepository analysisRepository;
    private final EmotionPeakRepository peakRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;
    private final AiClientService aiClientService;
    private final SseListener sseListener;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${hearmind.upload-dir:./uploads}")
    private String uploadDir;

    public VoiceService(
            VoiceRepository voiceRepository,
            VoiceSegmentRepository segmentRepository,
            VoiceAnalysisRepository analysisRepository,
            EmotionPeakRepository peakRepository,
            CategoryRepository categoryRepository,
            CategoryService categoryService,
            AiClientService aiClientService,
            SseListener sseListener) {
        this.voiceRepository = voiceRepository;
        this.segmentRepository = segmentRepository;
        this.analysisRepository = analysisRepository;
        this.peakRepository = peakRepository;
        this.categoryRepository = categoryRepository;
        this.categoryService = categoryService;
        this.aiClientService = aiClientService;
        this.sseListener = sseListener;
    }

    @Transactional
    public VoiceAnalyzeResponse uploadAndAnalyze(MultipartFile file, String name, Long clientId, Long userId) throws IOException {
        Category category = categoryService.getOwnedCategory(userId, clientId);

        Path uploadPath = Paths.get(uploadDir);
        Files.createDirectories(uploadPath);

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "audio.wav";
        String savedName = System.currentTimeMillis() + "_" + originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path savedFile = uploadPath.resolve(savedName);
        file.transferTo(savedFile.toFile());

        int sessionNumber = (int) voiceRepository.countByCategoryId(clientId) + 1;

        Voice voice = new Voice();
        voice.setName(name);
        voice.setCategoryId(clientId);
        voice.setUserId(userId);
        voice.setSessionNumber(sessionNumber);
        voice.setFilePath(savedFile.toAbsolutePath().toString());
        voice.setCategoryNameLabel(category.getName() + " · " + sessionNumber + "회차 상담");
        voice.setStatus(VoiceStatus.PROCESSING);
        voiceRepository.save(voice);

        sseListener.handleProgressEvent(String.valueOf(userId), "20");

        try {
            JsonNode data = aiClientService.analyzeVoice(savedFile.toAbsolutePath().toString(), String.valueOf(userId));

            voice.setDurationSec(data.path("duration_sec").asInt(0));
            voice.setPreviewText(data.path("preview_text").asText(""));
            voice.setStatus(VoiceStatus.COMPLETED);
            voiceRepository.save(voice);

            saveAnalysisResults(voice.getId(), data);
            return new VoiceAnalyzeResponse(voice.getId(), userId, "Analysis completed");
        } catch (Exception e) {
            voice.setStatus(VoiceStatus.FAILED);
            voice.setErrorMessage(e.getMessage());
            voiceRepository.save(voice);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Analysis failed: " + e.getMessage());
        }
    }

    private void saveAnalysisResults(Long voiceId, JsonNode data) throws Exception {
        analysisRepository.deleteByVoiceId(voiceId);
        peakRepository.deleteByVoiceId(voiceId);
        segmentRepository.deleteByVoiceId(voiceId);

        VoiceAnalysis analysis = new VoiceAnalysis();
        analysis.setVoiceId(voiceId);
        analysis.setEmotionTimelineJson(objectMapper.writeValueAsString(data.path("emotionTimeline")));
        analysis.setSummaryContent(data.path("analysis").path("summary").path("content").asText(""));
        analysis.setSuggestionsJson(objectMapper.writeValueAsString(
                data.path("analysis").path("suggestions").path("items")));
        analysis.setMetricsJson(objectMapper.writeValueAsString(
                data.path("analysis").path("summary").path("metrics")));
        analysisRepository.save(analysis);

        JsonNode peaks = data.path("analysis").path("emotionPeaks").path("peaks");
        int peakOrder = 0;
        for (JsonNode peak : peaks) {
            EmotionPeak ep = new EmotionPeak();
            ep.setVoiceId(voiceId);
            ep.setEmotion(peak.path("emotion").asText(""));
            ep.setEmoji(peak.path("emoji").asText("😤"));
            ep.setTimeRange(peak.path("timeRange").asText(""));
            ep.setIntensity(peak.path("intensity").asDouble(0));
            ep.setTriggerText(peak.path("trigger").asText(""));
            ep.setDescription(peak.path("description").asText(""));
            ep.setVoiceFeatures(peak.path("voiceFeatures").asText(""));
            ep.setSortOrder(peakOrder++);
            peakRepository.save(ep);
        }

        JsonNode scripts = data.path("scripts");
        int sortOrder = 0;
        for (JsonNode scriptPart : scripts) {
            String part = scriptPart.path("part").asText("상담");
            for (JsonNode seg : scriptPart.path("segments")) {
                VoiceSegment vs = new VoiceSegment();
                vs.setVoiceId(voiceId);
                vs.setPart(part);
                vs.setSpeaker(seg.path("speaker").asText("내담자"));
                vs.setText(seg.path("text").asText(""));
                vs.setStartSec(seg.path("start").asDouble(0));
                vs.setEndSec(seg.path("start").asDouble(0) + 5);
                vs.setMetricsJson(seg.path("metrics").isNull() ? null : seg.path("metrics").toString());
                vs.setDbListJson(seg.path("dB_list").toString());
                vs.setIsPeak(seg.path("isPeak").asBoolean(false));
                vs.setSortOrder(sortOrder++);
                segmentRepository.save(vs);
            }
        }
    }

    public VoiceListResponse listVoices(Long userId, Long clientId) {
        List<Voice> voices;
        if (clientId != null) {
            categoryService.getOwnedCategory(userId, clientId);
            voices = voiceRepository.findByCategoryIdOrderByCreatedAtDesc(clientId);
        } else {
            voices = voiceRepository.findByUserIdOrderByCreatedAtDesc(userId);
        }

        List<VoiceListItemDto> items = new ArrayList<>();
        for (Voice v : voices) {
            items.add(toListItem(v));
        }
        return new VoiceListResponse(items);
    }

    public VoiceDetailResponse getVoiceDetail(Long userId, Long voiceId) {
        Voice voice = getOwnedVoice(userId, voiceId);

        VoiceAnalysis analysis = analysisRepository.findByVoiceId(voiceId).orElse(null);
        List<EmotionPeak> peaks = peakRepository.findByVoiceIdOrderBySortOrderAsc(voiceId);
        List<VoiceSegment> segments = segmentRepository.findByVoiceIdOrderBySortOrderAscStartSecAsc(voiceId);

        VoiceDetailResponse response = new VoiceDetailResponse();
        response.setVoiceId(voice.getId());
        response.setVoiceName(voice.getName());
        response.setSessionLabel(voice.getCategoryNameLabel());
        response.setVoiceCreatedAt(voice.getCreatedAt().toString());
        response.setVoiceDuration(voice.getDurationSec() != null ? voice.getDurationSec() : 0);

        if (analysis != null) {
            try {
                Map<String, Object> timelineMap = objectMapper.readValue(
                        analysis.getEmotionTimelineJson(), new TypeReference<>() {});
                response.setEmotionTimeline(EmotionTimelineDto.fromMap(timelineMap));
                response.setAnalysis(buildAnalysisDto(analysis, peaks));
            } catch (Exception e) {
                response.setEmotionTimeline(defaultTimeline());
            }
        }

        try {
            response.setScripts(buildScripts(segments));
        } catch (Exception e) {
            response.setScripts(List.of());
        }
        return response;
    }

    @Transactional
    public void deleteVoice(Long userId, Long voiceId) throws IOException {
        Voice voice = getOwnedVoice(userId, voiceId);

        if (voice.getFilePath() != null) {
            Files.deleteIfExists(Paths.get(voice.getFilePath()));
        }

        analysisRepository.deleteByVoiceId(voiceId);
        peakRepository.deleteByVoiceId(voiceId);
        segmentRepository.deleteByVoiceId(voiceId);
        voiceRepository.delete(voice);
    }

    public Voice getOwnedVoice(Long userId, Long voiceId) {
        Voice voice = voiceRepository.findById(voiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Voice not found"));
        if (!voice.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return voice;
    }

    public List<Voice> getCompletedVoicesByCategory(Long categoryId) {
        return voiceRepository.findByCategoryIdAndStatusOrderByCreatedAtAsc(categoryId, VoiceStatus.COMPLETED);
    }

    private VoiceListItemDto toListItem(Voice v) {
        Category cat = categoryRepository.findById(v.getCategoryId()).orElse(null);
        return new VoiceListItemDto(
                v.getId(),
                v.getName(),
                v.getCategoryId(),
                deriveEmotionLabel(v.getId()),
                v.getCreatedAt().toString(),
                v.getDurationSec() != null ? v.getDurationSec() : 0,
                v.getPreviewText() != null ? v.getPreviewText() : "",
                cat != null ? cat.getName() : "",
                v.getSessionNumber()
        );
    }

    private String deriveEmotionLabel(Long voiceId) {
        return peakRepository.findByVoiceIdOrderBySortOrderAsc(voiceId).stream()
                .map(EmotionPeak::getEmotion)
                .distinct()
                .reduce((a, b) -> a + ", " + b)
                .orElse("분석 중");
    }

    private AnalysisSectionDto buildAnalysisDto(VoiceAnalysis analysis, List<EmotionPeak> peaks) throws Exception {
        SummaryMetricsDto metrics = objectMapper.readValue(
                analysis.getMetricsJson() != null ? analysis.getMetricsJson() : "{}",
                SummaryMetricsDto.class);
        SummarySectionDto summary = new SummarySectionDto("종합 분석", analysis.getSummaryContent(), metrics);

        List<EmotionPeakDto> peakList = new ArrayList<>();
        for (EmotionPeak p : peaks) {
            peakList.add(new EmotionPeakDto(
                    p.getEmotion(), p.getEmoji(), p.getTimeRange(), p.getIntensity(),
                    p.getTriggerText(), p.getDescription(), p.getVoiceFeatures()
            ));
        }
        EmotionPeaksSectionDto emotionPeaks = new EmotionPeaksSectionDto("감정 피크 구간", peakList);

        List<String> suggestions = objectMapper.readValue(
                analysis.getSuggestionsJson() != null ? analysis.getSuggestionsJson() : "[]",
                new TypeReference<>() {});
        SuggestionsSectionDto suggestionsSection = new SuggestionsSectionDto("상담 제안", suggestions);

        return new AnalysisSectionDto(summary, emotionPeaks, suggestionsSection);
    }

    private List<ScriptPartDto> buildScripts(List<VoiceSegment> segments) throws Exception {
        Map<String, List<VoiceSegmentDto>> grouped = new LinkedHashMap<>();
        for (VoiceSegment seg : segments) {
            grouped.computeIfAbsent(seg.getPart(), k -> new ArrayList<>());

            List<Number> dbList = seg.getDbListJson() != null
                    ? objectMapper.readValue(seg.getDbListJson(), new TypeReference<>() {}) : List.of();
            Map<String, Object> metrics = seg.getMetricsJson() != null
                    ? objectMapper.readValue(seg.getMetricsJson(), new TypeReference<>() {}) : null;

            grouped.get(seg.getPart()).add(new VoiceSegmentDto(
                    seg.getId(),
                    seg.getSpeaker(),
                    seg.getIsPeak(),
                    seg.getText(),
                    seg.getStartSec() != null ? seg.getStartSec().intValue() : 0,
                    "",
                    dbList,
                    metrics,
                    ""
            ));
        }

        List<ScriptPartDto> scripts = new ArrayList<>();
        for (Map.Entry<String, List<VoiceSegmentDto>> entry : grouped.entrySet()) {
            scripts.add(new ScriptPartDto(entry.getKey(), entry.getValue()));
        }
        return scripts;
    }

    private EmotionTimelineDto defaultTimeline() {
        EmotionTimelineDto dto = new EmotionTimelineDto();
        dto.setNeutral(List.of());
        dto.setHappiness(List.of());
        dto.setAnger(List.of());
        dto.setSadness(List.of());
        dto.setClientMask(List.of());
        return dto;
    }
}
