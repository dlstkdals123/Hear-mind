package com.hearmind.controller;

import com.hearmind.service.SseListener;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/voice/progress")
@Tag(name = "Voice", description = "상담 녹음 API")
public class SseController {

    @Autowired
    private SseListener sseListener;

    @GetMapping(value = "/{userId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "분석 진행률 SSE 구독",
            description = "text/event-stream으로 분석 진행률을 수신합니다. "
                    + "user_id는 로그인 응답의 user.user_id와 동일합니다. "
                    + "analyze 요청 **전에** EventSource(`/voice/progress/{user_id}`)로 구독하세요. "
                    + "Swagger UI Try-it-out은 SSE를 완전히 지원하지 않을 수 있습니다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "SSE 스트림",
            content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE,
                    schema = @Schema(type = "string", example = "data: 50\n\n")))
    public SseEmitter subscribeProgress(
            @Parameter(description = "상담사(로그인 사용자) ID — voice_id와 다릅니다") @PathVariable String userId) {
        SseEmitter emitter = new SseEmitter(-1L);
        sseListener.addEmitter(userId, emitter);

        emitter.onCompletion(() -> sseListener.removeEmitter(userId));
        emitter.onTimeout(() -> sseListener.removeEmitter(userId));
        emitter.onError((e) -> sseListener.removeEmitter(userId));

        return emitter;
    }
}
