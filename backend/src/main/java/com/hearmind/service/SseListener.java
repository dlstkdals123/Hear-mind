package com.hearmind.service;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SseListener {

    // Thread-safe map to store connections
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public void addEmitter(String userId, SseEmitter emitter) {
        emitters.put(userId, emitter);
    }

    public void removeEmitter(String userId) {
        emitters.remove(userId);
    }

    // Method to be called by Redis Message Listener when a progress event arrives
    public void handleProgressEvent(String userId, String progressValue) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event().data(progressValue));
                
                // If process is complete, close the connection gracefully
                if ("100".equals(progressValue.trim())) {
                    emitter.complete();
                    emitters.remove(userId);
                }
            } catch (IOException e) {
                emitter.completeWithError(e);
                emitters.remove(userId);
            }
        }
    }
}
